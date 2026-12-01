<?php

namespace Tests\Feature;

use App\Mail\TwoFactorResetMail;
use App\Models\AdminAuditLog;
use App\Models\Device;
use App\Models\User;
use Illuminate\Auth\Notifications\ResetPassword;
use Illuminate\Auth\Notifications\VerifyEmail;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Mail;
use Illuminate\Support\Facades\Notification;
use Tests\TestCase;

class AdminSupportTest extends TestCase
{
    use RefreshDatabase;

    private function admin(): User
    {
        $admin = User::factory()->admin()->create([
            'two_factor_confirmed_at' => now(),
        ]);

        $this->withSession(['auth.password_confirmed_at' => time()]);

        return $admin;
    }

    public function test_admin_can_resend_email_verification(): void
    {
        Notification::fake();

        $admin = $this->admin();
        $user = User::factory()->unverified()->create();

        $this->actingAs($admin)
            ->post(route('admin.users.resend-verification', $user))
            ->assertRedirect();

        Notification::assertSentTo($user, VerifyEmail::class);
        $this->assertDatabaseHas('admin_audit_logs', [
            'admin_id' => $admin->id,
            'target_user_id' => $user->id,
            'action' => 'user.verification_resent',
        ]);
    }

    public function test_admin_cannot_resend_verification_to_verified_user(): void
    {
        $admin = $this->admin();
        $user = User::factory()->create();

        $this->actingAs($admin)
            ->from(route('admin.users.show', $user))
            ->post(route('admin.users.resend-verification', $user))
            ->assertRedirect(route('admin.users.show', $user))
            ->assertSessionHasErrors('user');
    }

    public function test_admin_can_send_password_reset_link(): void
    {
        Notification::fake();

        $admin = $this->admin();
        $user = User::factory()->create();

        $this->actingAs($admin)
            ->post(route('admin.users.password-reset', $user))
            ->assertRedirect();

        Notification::assertSentTo($user, ResetPassword::class);
        $this->assertDatabaseHas('admin_audit_logs', [
            'admin_id' => $admin->id,
            'target_user_id' => $user->id,
            'action' => 'user.password_reset_sent',
        ]);
    }

    public function test_admin_can_request_two_factor_reset_by_email(): void
    {
        Mail::fake();

        $admin = $this->admin();
        $user = User::factory()->create([
            'two_factor_secret' => encrypt('JBSWY3DPEHPK3PXP'),
            'two_factor_confirmed_at' => now(),
        ]);

        $this->actingAs($admin)
            ->post(route('admin.users.two-factor-reset', $user))
            ->assertRedirect();

        Mail::assertSent(TwoFactorResetMail::class, fn (TwoFactorResetMail $mail) => $mail->hasTo($user->email));
        $this->assertDatabaseHas('two_factor_reset_tokens', [
            'user_id' => $user->id,
            'requested_by' => $admin->id,
            'used_at' => null,
        ]);
        $this->assertDatabaseHas('admin_audit_logs', [
            'admin_id' => $admin->id,
            'target_user_id' => $user->id,
            'action' => 'user.two_factor_reset_requested',
        ]);
    }

    public function test_admin_can_revoke_all_sessions_and_tokens(): void
    {
        $admin = $this->admin();
        $user = User::factory()->create();
        $user->createToken('test');

        $this->actingAs($admin)
            ->post(route('admin.users.revoke-sessions', $user))
            ->assertRedirect();

        $this->assertSame(0, $user->tokens()->count());
        $this->assertDatabaseHas('admin_audit_logs', [
            'admin_id' => $admin->id,
            'target_user_id' => $user->id,
            'action' => 'user.sessions_revoked',
        ]);
    }

    public function test_admin_can_revoke_a_device(): void
    {
        $admin = $this->admin();
        $user = User::factory()->create();
        $device = Device::create([
            'user_id' => $user->id,
            'name' => 'Tablet',
            'platform' => 'android',
            'public_key' => 'public',
            'wrapped_master_key' => 'wrapped',
            'last_seen_at' => now(),
        ]);

        $this->actingAs($admin)
            ->post(route('admin.users.devices.revoke', [$user, $device]))
            ->assertRedirect();

        $this->assertNotNull($device->fresh()->revoked_at);
        $this->assertDatabaseHas('admin_audit_logs', [
            'admin_id' => $admin->id,
            'target_user_id' => $user->id,
            'action' => 'user.device_revoked',
        ]);
    }

    public function test_admin_can_suspend_and_reactivate_a_user(): void
    {
        $admin = $this->admin();
        $user = User::factory()->create([
            'email' => 'suspend-me@example.com',
            'password' => 'Password12345!',
        ]);
        $user->createToken('android');

        $this->actingAs($admin)
            ->post(route('admin.users.suspend', $user), ['reason' => 'Solicitud del usuario'])
            ->assertRedirect();

        $user->refresh();
        $this->assertNotNull($user->suspended_at);
        $this->assertSame(0, $user->tokens()->count());

        $this->postJson('/api/v1/auth/login', [
            'email' => 'suspend-me@example.com',
            'password' => 'Password12345!',
        ])->assertForbidden()
            ->assertJsonPath('code', 'account_suspended');

        $this->actingAs($admin)
            ->post(route('admin.users.reactivate', $user))
            ->assertRedirect();

        $this->assertNull($user->fresh()->suspended_at);
        $this->assertDatabaseHas('admin_audit_logs', [
            'admin_id' => $admin->id,
            'target_user_id' => $user->id,
            'action' => 'user.suspended',
        ]);
        $this->assertDatabaseHas('admin_audit_logs', [
            'admin_id' => $admin->id,
            'target_user_id' => $user->id,
            'action' => 'user.reactivated',
        ]);
    }

    public function test_suspended_user_is_logged_out_of_web(): void
    {
        $user = User::factory()->suspended()->create();

        $this->actingAs($user)
            ->get('/dashboard')
            ->assertRedirect(route('login'));

        $this->assertGuest('web');
    }

    public function test_suspended_user_cannot_use_api_token(): void
    {
        $user = User::factory()->suspended()->create();
        $token = $user->createToken('android')->plainTextToken;

        $this->withHeader('Authorization', 'Bearer '.$token)
            ->getJson('/api/v1/me')
            ->assertForbidden()
            ->assertJsonPath('code', 'account_suspended');
    }

    public function test_admin_cannot_suspend_self(): void
    {
        $admin = $this->admin();

        $this->actingAs($admin)
            ->from(route('admin.users.show', $admin))
            ->post(route('admin.users.suspend', $admin), ['reason' => 'Prueba'])
            ->assertRedirect(route('admin.users.show', $admin))
            ->assertSessionHasErrors('user');

        $this->assertNull($admin->fresh()->suspended_at);
    }

    public function test_admin_audit_log_contains_the_reason(): void
    {
        $admin = $this->admin();
        $user = User::factory()->create();

        $this->actingAs($admin)
            ->post(route('admin.users.suspend', $user), ['reason' => 'Cuenta comprometida']);

        $log = AdminAuditLog::query()->where('action', 'user.suspended')->firstOrFail();
        $this->assertSame('Cuenta comprometida', $log->metadata['reason']);
    }

    public function test_destructive_action_requires_password_confirmation(): void
    {
        $admin = User::factory()->admin()->create([
            'two_factor_confirmed_at' => now(),
        ]);
        $user = User::factory()->create();

        $this->actingAs($admin)
            ->post(route('admin.users.suspend', $user), ['reason' => 'Prueba'])
            ->assertRedirect(route('password.confirm'));

        $this->assertNull($user->fresh()->suspended_at);
    }

    public function test_password_confirmation_returns_to_the_admin_page(): void
    {
        $admin = User::factory()->admin()->create([
            'two_factor_confirmed_at' => now(),
        ]);
        $user = User::factory()->create();

        $this->actingAs($admin)
            ->from(route('admin.users.show', $user))
            ->post(route('admin.users.suspend', $user), ['reason' => 'Prueba'])
            ->assertRedirect(route('password.confirm'));

        $this->post(route('password.confirm.store'), [
            'password' => 'password',
        ])->assertRedirect(route('admin.users.show', $user));
    }

    public function test_password_confirmation_does_not_redirect_to_an_external_referer(): void
    {
        $admin = User::factory()->admin()->create([
            'two_factor_confirmed_at' => now(),
        ]);
        $user = User::factory()->create();

        $this->actingAs($admin)
            ->from('https://evil.example/phishing')
            ->post(route('admin.users.suspend', $user), ['reason' => 'Prueba'])
            ->assertRedirect(route('password.confirm'));

        $this->post(route('password.confirm.store'), [
            'password' => 'password',
        ])->assertRedirect(route('admin.dashboard'));
    }
}
