<?php

namespace Tests\Feature\Api\V1;

use App\Models\PairingSession;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Tests\TestCase;

class PairingTest extends TestCase
{
    use RefreshDatabase;

    public function test_web_can_create_a_pairing_code_and_android_can_join(): void
    {
        $user = User::factory()->create();
        $this->actingAs($user);

        $created = $this->postJson('/api/web/pairing')
            ->assertCreated()
            ->assertJsonStructure(['data' => ['id', 'code', 'expires_at']]);

        $sessionId = $created->json('data.id');
        $code = $created->json('data.code');

        $this->assertMatchesRegularExpression('/^\d{6}$/', $code);

        $this->actingAs($user, 'sanctum')
            ->postJson('/api/v1/pairing/join', [
                'code' => $code,
                'public_key' => base64_encode('android-public-key'),
                'device_name' => 'Xiaomi Pad 6',
            ])
            ->assertOk()
            ->assertJsonPath('data.status', 'joined');

        $this->actingAs($user)
            ->getJson("/api/web/pairing/{$sessionId}")
            ->assertOk()
            ->assertJsonPath('data.status', 'joined')
            ->assertJsonPath('data.public_key', base64_encode('android-public-key'));

        $this->actingAs($user)
            ->postJson("/api/web/pairing/{$sessionId}/approve", [
                'encrypted_master_key' => base64_encode('encrypted-master-key'),
            ])
            ->assertOk()
            ->assertJsonPath('data.status', 'approved');

        $this->actingAs($user, 'sanctum')
            ->getJson("/api/v1/pairing/{$sessionId}")
            ->assertOk()
            ->assertJsonPath('data.status', 'approved')
            ->assertJsonPath('data.encrypted_master_key', base64_encode('encrypted-master-key'));
    }

    public function test_pairing_join_is_not_blocked_by_other_authenticated_requests(): void
    {
        $user = User::factory()->create();
        $this->actingAs($user);

        $created = $this->postJson('/api/web/pairing')
            ->assertCreated();

        $code = $created->json('data.code');

        $this->actingAs($user, 'sanctum');

        for ($attempt = 0; $attempt < 15; $attempt++) {
            $this->getJson('/api/v1/me')->assertOk();
        }

        $this->postJson('/api/v1/pairing/join', [
            'code' => $code,
            'public_key' => base64_encode('android-public-key'),
            'device_name' => 'Samsung SM-S721B',
        ])
            ->assertOk()
            ->assertJsonPath('data.status', 'joined');
    }

    public function test_pairing_join_rate_limit_returns_a_friendly_message(): void
    {
        $user = User::factory()->create();
        $this->actingAs($user);

        $created = $this->postJson('/api/web/pairing')->assertCreated();
        $code = $created->json('data.code');

        $this->actingAs($user, 'sanctum');

        for ($attempt = 0; $attempt < 10; $attempt++) {
            $this->postJson('/api/v1/pairing/join', [
                'code' => $code,
                'public_key' => base64_encode('android-public-key'),
                'device_name' => 'Samsung SM-S721B',
            ])->assertOk();
        }

        $this->postJson('/api/v1/pairing/join', [
            'code' => $code,
            'public_key' => base64_encode('android-public-key'),
            'device_name' => 'Samsung SM-S721B',
        ])
            ->assertStatus(429)
            ->assertJsonPath(
                'message',
                __('Demasiados intentos. Espera un momento y vuelve a intentar.'),
            );
    }

    public function test_web_can_create_a_handoff_and_android_can_claim_it_once(): void
    {
        $user = User::factory()->create();
        $secret = base64_encode(random_bytes(32));
        $secretHash = hash('sha256', $secret);
        $encryptedMasterKey = base64_encode('sealed-master-key');

        $created = $this->actingAs($user)
            ->postJson('/api/web/pairing/handoff', [
                'secret_hash' => $secretHash,
                'encrypted_master_key' => $encryptedMasterKey,
            ])
            ->assertCreated()
            ->assertJsonStructure(['data' => ['id', 'expires_at']])
            ->assertJsonMissingPath('data.secret_hash');

        $sessionId = $created->json('data.id');

        $this->actingAs($user, 'sanctum')
            ->postJson('/api/v1/pairing/claim', [
                'session' => $sessionId,
                'secret' => base64_encode('wrong-secret'),
                'device_name' => 'Samsung SM-S721B',
            ])
            ->assertStatus(422);

        $this->actingAs($user, 'sanctum')
            ->postJson('/api/v1/pairing/claim', [
                'session' => $sessionId,
                'secret' => $secret,
                'device_name' => 'Samsung SM-S721B',
            ])
            ->assertOk()
            ->assertJsonPath('data.encrypted_master_key', $encryptedMasterKey);

        $this->actingAs($user, 'sanctum')
            ->postJson('/api/v1/pairing/claim', [
                'session' => $sessionId,
                'secret' => $secret,
                'device_name' => 'Samsung SM-S721B',
            ])
            ->assertStatus(422);

        $this->assertDatabaseHas('pairing_sessions', [
            'id' => $sessionId,
            'status' => 'used',
            'payload' => null,
        ]);

        $this->actingAs($user)
            ->getJson("/api/web/pairing/{$sessionId}")
            ->assertOk()
            ->assertJsonPath('data.status', 'used');
    }

    public function test_handoff_claim_rejects_an_expired_session(): void
    {
        $user = User::factory()->create();
        $secret = base64_encode(random_bytes(32));
        $session = PairingSession::create([
            'user_id' => $user->id,
            'purpose' => 'pair_device',
            'code_hash' => hash('sha256', $secret),
            'payload' => base64_encode('sealed-master-key'),
            'status' => 'ready',
            'expires_at' => now()->subMinute(),
        ]);

        $this->actingAs($user, 'sanctum')
            ->postJson('/api/v1/pairing/claim', [
                'session' => $session->id,
                'secret' => $secret,
                'device_name' => 'Samsung SM-S721B',
            ])
            ->assertStatus(422);
    }

    public function test_handoff_claim_rejects_another_user(): void
    {
        $owner = User::factory()->create();
        $other = User::factory()->create();
        $secret = base64_encode(random_bytes(32));
        $session = PairingSession::create([
            'user_id' => $owner->id,
            'purpose' => 'pair_device',
            'code_hash' => hash('sha256', $secret),
            'payload' => base64_encode('sealed-master-key'),
            'status' => 'ready',
            'expires_at' => now()->addMinutes(10),
        ]);

        $this->actingAs($other, 'sanctum')
            ->postJson('/api/v1/pairing/claim', [
                'session' => $session->id,
                'secret' => $secret,
                'device_name' => 'Samsung SM-S721B',
            ])
            ->assertStatus(404);
    }

    public function test_pairing_rejects_a_wrong_code(): void
    {
        $user = User::factory()->create();
        $this->actingAs($user);

        $this->postJson('/api/web/pairing')->assertCreated();

        $this->actingAs($user, 'sanctum')
            ->postJson('/api/v1/pairing/join', [
                'code' => '000000',
                'public_key' => base64_encode('android-public-key'),
                'device_name' => 'Xiaomi Pad 6',
            ])
            ->assertStatus(422);
    }

    public function test_expired_pairing_is_rejected(): void
    {
        $user = User::factory()->create();
        $session = PairingSession::create([
            'user_id' => $user->id,
            'purpose' => 'pair_device',
            'code_hash' => hash_hmac('sha256', '123456', (string) config('app.key')),
            'status' => 'pending',
            'expires_at' => now()->subMinute(),
        ]);

        $this->actingAs($user, 'sanctum')
            ->postJson('/api/v1/pairing/join', [
                'code' => '123456',
                'public_key' => base64_encode('android-public-key'),
                'device_name' => 'Xiaomi Pad 6',
            ])
            ->assertStatus(422);

        $this->assertSame('expired', $session->fresh()->status);
    }
}
