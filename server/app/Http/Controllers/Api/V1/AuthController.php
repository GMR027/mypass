<?php

namespace App\Http\Controllers\Api\V1;

use App\Http\Controllers\Controller;
use App\Models\User;
use App\Rules\AdultBirthDate;
use App\Services\TwoFactorChallenge;
use Illuminate\Auth\Events\Registered;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Carbon;
use Illuminate\Support\Facades\Hash;
use Illuminate\Validation\Rules\Password;

class AuthController extends Controller
{
    public function register(Request $request): JsonResponse
    {
        $data = $request->validate([
            'name' => ['required', 'string', 'max:120'],
            'email' => ['required', 'string', 'lowercase', 'email', 'max:255', 'unique:users,email'],
            'password' => ['required', 'confirmed', Password::min(12)->letters()->numbers()],
            'birth_date' => ['required', 'date_format:Y-m-d', new AdultBirthDate],
            'locale' => ['sometimes', 'string', 'in:es-MX,en'],
            'simple_mode' => ['sometimes', 'boolean'],
            'easy_mode' => ['sometimes', 'nullable', 'boolean'],
            'device_name' => ['sometimes', 'string', 'max:120'],
        ]);

        $isSenior = Carbon::parse($data['birth_date'])->age >= User::SENIOR_AGE;

        $user = User::create([
            'name' => $data['name'],
            'email' => $data['email'],
            'password' => $data['password'],
            'birth_date' => $data['birth_date'],
            'locale' => $data['locale'] ?? 'es-MX',
            'simple_mode' => $data['simple_mode'] ?? $isSenior,
            'easy_mode' => $data['easy_mode'] ?? null,
        ]);

        event(new Registered($user));

        return response()->json([
            'user' => $this->userPayload($user),
            'message' => __('Te enviamos un enlace de confirmación a :email.', ['email' => $user->email]),
            'email_verified' => false,
        ], 201);
    }

    public function login(Request $request, TwoFactorChallenge $twoFactorChallenge): JsonResponse
    {
        $data = $request->validate([
            'email' => ['required', 'string', 'lowercase', 'email'],
            'password' => ['required', 'string'],
            'device_name' => ['sometimes', 'string', 'max:120'],
        ]);

        $user = User::where('email', $data['email'])->first();

        if (! $user || ! Hash::check($data['password'], $user->password)) {
            return response()->json([
                'message' => __('Las credenciales no son correctas.'),
            ], 422);
        }

        if (! $user->hasVerifiedEmail()) {
            return response()->json([
                'message' => __('Confirma tu correo antes de entrar. Revisa el enlace que enviamos a :email.', ['email' => $user->email]),
                'email_unverified' => true,
            ], 403);
        }

        if ($user->isSuspended()) {
            return response()->json([
                'message' => __('Tu cuenta está suspendida. Contacta al administrador de la plataforma.'),
                'code' => 'account_suspended',
            ], 403);
        }

        if ($twoFactorChallenge->requiresVerification($user)) {
            return response()->json(
                $twoFactorChallenge->start($user, $data['device_name'] ?? 'Android'),
            );
        }

        $token = $user->createToken($data['device_name'] ?? 'web')->plainTextToken;

        return response()->json([
            'user' => $this->userPayload($user),
            'token' => $token,
        ]);
    }

    public function me(Request $request): JsonResponse
    {
        return response()->json([
            'user' => $this->userPayload($request->user()),
        ]);
    }

    public function logout(Request $request): JsonResponse
    {
        $request->user()->currentAccessToken()?->delete();

        return response()->json(['message' => __('Sesión cerrada.')]);
    }

    private function userPayload(User $user): array
    {
        return [
            'id' => $user->public_id,
            'name' => $user->name,
            'email' => $user->email,
            'avatar_url' => $user->avatar_url,
            'locale' => $user->locale,
            'simple_mode' => $user->simple_mode,
            'easy_mode' => $user->usesEasyMode(),
            'age_group' => $user->age_group,
            'birth_date' => $user->birth_date?->toDateString(),
            'has_two_factor' => $user->two_factor_secret !== null && $user->two_factor_confirmed_at !== null,
            'has_email_two_factor' => $user->email_two_factor_enabled,
            'email_verified' => $user->hasVerifiedEmail(),
        ];
    }
}
