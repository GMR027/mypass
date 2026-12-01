<?php

namespace Tests\Feature;

use App\Models\TwoFactorResetToken;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Str;
use Tests\TestCase;

class TwoFactorResetTest extends TestCase
{
    use RefreshDatabase;

    /**
     * @return array{0:User,1:string}
     */
    private function tokenFor(?User $requestedBy = null): array
    {
        $user = User::factory()->create([
            'two_factor_secret' => encrypt('JBSWY3DPEHPK3PXP'),
            'two_factor_recovery_codes' => encrypt(json_encode(['one', 'two'])),
            'two_factor_confirmed_at' => now(),
        ]);

        $plain = Str::random(64);
        TwoFactorResetToken::create([
            'user_id' => $user->id,
            'requested_by' => $requestedBy?->id,
            'token_hash' => hash('sha256', $plain),
            'expires_at' => now()->addMinutes(30),
        ]);

        return [$user, $plain];
    }

    public function test_valid_link_shows_confirmation_page(): void
    {
        [$user, $plain] = $this->tokenFor();

        $this->get(route('two-factor-reset.show', ['token' => $plain]))
            ->assertOk()
            ->assertSee('Desactivar tu segundo factor')
            ->assertSee('***');
    }

    public function test_invalid_link_shows_expired_page(): void
    {
        $this->get(route('two-factor-reset.show', ['token' => Str::random(64)]))
            ->assertOk()
            ->assertSee('Enlace no válido');
    }

    public function test_confirmation_clears_two_factor_tokens_and_sessions(): void
    {
        $admin = User::factory()->admin()->create([
            'two_factor_confirmed_at' => now(),
        ]);
        [$user, $plain] = $this->tokenFor($admin);
        $user->createToken('android');

        $this->post(route('two-factor-reset.confirm', ['token' => $plain]))
            ->assertRedirect(route('login'));

        $user->refresh();
        $this->assertNull($user->two_factor_secret);
        $this->assertNull($user->two_factor_recovery_codes);
        $this->assertNull($user->two_factor_confirmed_at);
        $this->assertSame(0, $user->tokens()->count());
        $this->assertNotNull(TwoFactorResetToken::query()->firstOrFail()->used_at);
        $this->assertDatabaseHas('user_notifications', [
            'user_id' => $user->id,
            'type' => 'security_alert',
        ]);
        $this->assertDatabaseHas('admin_audit_logs', [
            'admin_id' => $admin->id,
            'target_user_id' => $user->id,
            'action' => 'user.two_factor_reset_completed',
        ]);
    }

    public function test_expired_token_cannot_be_used(): void
    {
        [$user, $plain] = $this->tokenFor();
        TwoFactorResetToken::query()->update(['expires_at' => now()->subMinute()]);

        $this->from(route('two-factor-reset.show', ['token' => $plain]))
            ->post(route('two-factor-reset.confirm', ['token' => $plain]))
            ->assertRedirect(route('two-factor-reset.show', ['token' => $plain]))
            ->assertSessionHasErrors('token');

        $this->assertNotNull($user->fresh()->two_factor_confirmed_at);
    }

    public function test_token_can_only_be_used_once(): void
    {
        [$user, $plain] = $this->tokenFor();

        $this->post(route('two-factor-reset.confirm', ['token' => $plain]))
            ->assertRedirect(route('login'));

        $this->from(route('two-factor-reset.show', ['token' => $plain]))
            ->post(route('two-factor-reset.confirm', ['token' => $plain]))
            ->assertRedirect(route('two-factor-reset.show', ['token' => $plain]))
            ->assertSessionHasErrors('token');

        $this->assertNull($user->fresh()->two_factor_confirmed_at);
    }

    public function test_console_command_resets_two_factor_with_force(): void
    {
        $user = User::factory()->create([
            'email' => 'cli-reset@example.com',
            'two_factor_secret' => encrypt('JBSWY3DPEHPK3PXP'),
            'two_factor_confirmed_at' => now(),
        ]);

        $this->artisan('mypass:user:reset-2fa', [
            'email' => 'cli-reset@example.com',
            '--force' => true,
        ])->assertSuccessful();

        $this->assertNull($user->fresh()->two_factor_confirmed_at);
        $this->assertDatabaseHas('audit_events', [
            'user_id' => $user->id,
            'event' => 'two_factor_reset_cli',
        ]);
    }
}
