<?php

namespace App\Http\Controllers\Api\V1;

use App\Http\Controllers\Controller;
use App\Models\PairingSession;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class PairingController extends Controller
{
    public function create(Request $request): JsonResponse
    {
        $user = $request->user();

        PairingSession::where('user_id', $user->id)
            ->whereIn('status', ['pending', 'joined', 'ready'])
            ->where('expires_at', '>', now())
            ->update(['status' => 'expired', 'payload' => null]);

        $code = str_pad((string) random_int(0, 999999), 6, '0', STR_PAD_LEFT);
        $session = PairingSession::create([
            'user_id' => $user->id,
            'purpose' => 'pair_device',
            'code_hash' => $this->hashCode($code),
            'status' => 'pending',
            'expires_at' => now()->addMinutes(10),
        ]);

        return response()->json([
            'data' => [
                'id' => $session->id,
                'code' => $code,
                'expires_at' => $session->expires_at->toIso8601String(),
            ],
        ], 201);
    }

    /**
     * Crea una sesión de conexión con el paquete de la master key ya cifrado
     * en el navegador. El servidor solo guarda el cifrado y el hash de la
     * llave que viaja en el QR; nunca ve la llave ni la master key.
     */
    public function createHandoff(Request $request): JsonResponse
    {
        $data = $request->validate([
            'secret_hash' => ['required', 'string', 'regex:/^[a-f0-9]{64}$/'],
            'encrypted_master_key' => ['required', 'string', 'max:100000'],
        ]);

        $user = $request->user();

        PairingSession::where('user_id', $user->id)
            ->whereIn('status', ['pending', 'joined', 'ready'])
            ->update(['status' => 'expired', 'payload' => null]);

        $session = PairingSession::create([
            'user_id' => $user->id,
            'purpose' => 'pair_device',
            'code_hash' => $data['secret_hash'],
            'payload' => $data['encrypted_master_key'],
            'status' => 'ready',
            'expires_at' => now()->addMinutes(10),
        ]);

        return response()->json([
            'data' => [
                'id' => $session->id,
                'expires_at' => $session->expires_at->toIso8601String(),
            ],
        ], 201);
    }

    /**
     * Entrega el paquete cifrado una sola vez al celular autenticado.
     */
    public function claim(Request $request): JsonResponse
    {
        $data = $request->validate([
            'session' => ['required', 'uuid'],
            'secret' => ['required', 'string', 'max:200'],
            'device_name' => ['required', 'string', 'max:120'],
        ]);

        $result = DB::transaction(function () use ($data, $request): array {
            $session = PairingSession::where('user_id', $request->user()->id)
                ->where('purpose', 'pair_device')
                ->whereKey($data['session'])
                ->lockForUpdate()
                ->first();

            if (! $session) {
                return ['status' => 404, 'message' => __('El código de conexión no existe.')];
            }

            if ($session->used_at !== null || $session->status === 'used') {
                return ['status' => 422, 'message' => __('El código ya se usó. Genera uno nuevo.')];
            }

            if ($session->status !== 'ready' || $session->expires_at->isPast()) {
                return ['status' => 422, 'message' => __('El código venció. Genera uno nuevo.')];
            }

            if (! hash_equals($session->code_hash, hash('sha256', $data['secret']))) {
                return ['status' => 422, 'message' => __('El código de conexión no es válido.')];
            }

            $encrypted = (string) $session->payload;

            if ($encrypted === '') {
                return ['status' => 422, 'message' => __('El código no tiene datos. Genera uno nuevo.')];
            }

            $session->forceFill([
                'status' => 'used',
                'device_name' => $data['device_name'],
                'used_at' => now(),
                'payload' => null,
            ])->save();

            return ['status' => 200, 'encrypted' => $encrypted, 'id' => $session->id];
        });

        if ($result['status'] !== 200) {
            return response()->json(['message' => $result['message']], $result['status']);
        }

        return response()->json([
            'data' => [
                'id' => $result['id'],
                'encrypted_master_key' => $result['encrypted'],
            ],
        ]);
    }

    public function show(Request $request, string $session): JsonResponse
    {
        $pairing = $this->findForUser($request, $session);

        if ($pairing->used_at !== null || $pairing->status === 'used') {
            return response()->json([
                'data' => [
                    'id' => $pairing->id,
                    'status' => 'used',
                ],
            ]);
        }

        if ($this->isExpired($pairing)) {
            return response()->json([
                'data' => [
                    'id' => $pairing->id,
                    'status' => 'expired',
                ],
            ]);
        }

        $payload = [
            'id' => $pairing->id,
            'status' => $pairing->status,
            'expires_at' => $pairing->expires_at->toIso8601String(),
        ];

        if ($pairing->status === 'joined') {
            $payload['public_key'] = $pairing->public_key;
            $payload['device_name'] = $pairing->device_name;
        }

        return response()->json(['data' => $payload]);
    }

    public function approve(Request $request, string $session): JsonResponse
    {
        $data = $request->validate([
            'encrypted_master_key' => ['required', 'string'],
        ]);

        $pairing = $this->findForUser($request, $session);

        if ($this->isExpired($pairing)) {
            return response()->json(['message' => __('El código venció. Genera uno nuevo.')], 422);
        }

        if ($pairing->status !== 'joined') {
            return response()->json([
                'message' => __('El celular todavía no se ha conectado con el código.'),
            ], 422);
        }

        $pairing->forceFill([
            'payload' => $data['encrypted_master_key'],
            'status' => 'approved',
            'approved_at' => now(),
        ])->save();

        return response()->json([
            'data' => [
                'id' => $pairing->id,
                'status' => 'approved',
            ],
        ]);
    }

    public function join(Request $request): JsonResponse
    {
        $data = $request->validate([
            'code' => ['required', 'string', 'regex:/^\d{6}$/'],
            'public_key' => ['required', 'string'],
            'device_name' => ['required', 'string', 'max:120'],
        ]);

        PairingSession::where('user_id', $request->user()->id)
            ->whereIn('status', ['pending', 'joined'])
            ->where('expires_at', '<=', now())
            ->update(['status' => 'expired']);

        $candidates = PairingSession::where('user_id', $request->user()->id)
            ->whereIn('status', ['pending', 'joined'])
            ->where('expires_at', '>', now())
            ->orderByDesc('created_at')
            ->get();

        $pairing = $candidates->first(
            fn (PairingSession $candidate) => hash_equals(
                $candidate->code_hash,
                $this->hashCode($data['code']),
            )
        );

        if (! $pairing) {
            return response()->json([
                'message' => __('El código no es válido o venció.'),
            ], 422);
        }

        $pairing->forceFill([
            'public_key' => $data['public_key'],
            'device_name' => $data['device_name'],
            'status' => 'joined',
            'joined_at' => now(),
        ])->save();

        return response()->json([
            'data' => [
                'id' => $pairing->id,
                'status' => 'joined',
            ],
        ]);
    }

    public function androidShow(Request $request, string $session): JsonResponse
    {
        $pairing = $this->findForUser($request, $session);

        if ($this->isExpired($pairing)) {
            return response()->json([
                'data' => ['id' => $pairing->id, 'status' => 'expired'],
            ]);
        }

        $payload = [
            'id' => $pairing->id,
            'status' => $pairing->status,
        ];

        if ($pairing->status === 'approved') {
            $payload['encrypted_master_key'] = $pairing->payload;
        }

        return response()->json(['data' => $payload]);
    }

    private function findForUser(Request $request, string $session): PairingSession
    {
        return PairingSession::where('user_id', $request->user()->id)
            ->findOrFail($session);
    }

    private function hashCode(string $code): string
    {
        return hash_hmac('sha256', $code, (string) config('app.key'));
    }

    private function isExpired(PairingSession $session): bool
    {
        if ($session->status === 'expired' || $session->used_at !== null) {
            return true;
        }

        if ($session->expires_at->isPast()) {
            $session->forceFill(['status' => 'expired'])->save();

            return true;
        }

        return false;
    }
}
