<?php

namespace Tests\Feature;

use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Tests\TestCase;

class AdminAccessTest extends TestCase
{
    use RefreshDatabase;

    public function test_guest_is_redirected_from_admin_panel(): void
    {
        $this->get('/admin')->assertRedirect('/login');
    }

    public function test_regular_user_cannot_access_admin_panel(): void
    {
        $user = User::factory()->create();

        $this->actingAs($user)
            ->get('/admin')
            ->assertForbidden();
    }

    public function test_admin_without_two_factor_is_redirected_to_security_settings(): void
    {
        $admin = User::factory()->admin()->create();

        $this->actingAs($admin)
            ->get('/admin')
            ->assertRedirect(route('settings.security'));
    }

    public function test_admin_with_two_factor_can_access_panel(): void
    {
        $admin = User::factory()->admin()->create([
            'two_factor_confirmed_at' => now(),
        ]);

        $this->actingAs($admin)
            ->withSession(['auth.password_confirmed_at' => time()])
            ->get('/admin')
            ->assertOk()
            ->assertSee('Resumen de la plataforma');
    }

    public function test_password_confirmation_page_renders(): void
    {
        $admin = User::factory()->admin()->create([
            'two_factor_confirmed_at' => now(),
        ]);

        $this->actingAs($admin)
            ->get(route('password.confirm'))
            ->assertOk()
            ->assertSee('Confirma tu contraseña');
    }

    public function test_password_confirmation_returns_to_the_admin_panel(): void
    {
        $admin = User::factory()->admin()->create([
            'two_factor_confirmed_at' => now(),
        ]);

        $this->actingAs($admin)
            ->get(route('admin.dashboard'))
            ->assertRedirect(route('password.confirm'));

        $this->post(route('password.confirm.store'), [
            'password' => 'password',
        ])->assertRedirect(route('admin.dashboard'));
    }

    public function test_admin_pages_render_with_data(): void
    {
        $admin = User::factory()->admin()->create([
            'two_factor_confirmed_at' => now(),
        ]);
        $user = User::factory()->create([
            'email' => 'support-target@example.com',
        ]);

        $this->actingAs($admin)->withSession(['auth.password_confirmed_at' => time()])->get(route('admin.users.index'))
            ->assertOk()
            ->assertSee('support-target@example.com');

        $this->actingAs($admin)->get(route('admin.users.show', $user))
            ->assertOk()
            ->assertSee('support-target@example.com');

        $this->actingAs($admin)->get(route('admin.announcements.index'))
            ->assertOk()
            ->assertSee('Avisos');

        $this->actingAs($admin)->get(route('admin.announcements.create'))
            ->assertOk()
            ->assertSee('Nuevo aviso');

        $this->actingAs($admin)->get(route('admin.audit.index'))
            ->assertOk()
            ->assertSee('Auditoría del panel');
    }

    public function test_first_registered_user_is_not_admin_anymore(): void
    {
        $this->postJson('/api/v1/auth/register', [
            'name' => 'Primera Cuenta',
            'email' => 'primera@example.com',
            'password' => 'Password12345!',
            'password_confirmation' => 'Password12345!',
            'birth_date' => '1990-01-01',
        ])->assertCreated();

        $this->assertFalse(User::query()->firstOrFail()->is_admin);
    }

    public function test_admin_command_grants_and_revokes_access(): void
    {
        $user = User::factory()->create([
            'email' => 'admin-command@example.com',
        ]);

        $this->artisan('mypass:admin', ['email' => $user->email])
            ->assertSuccessful();

        $this->assertTrue($user->fresh()->is_admin);

        $otherAdmin = User::factory()->admin()->create();
        $this->assertNotNull($otherAdmin);

        $this->artisan('mypass:admin', [
            'email' => $user->email,
            '--revoke' => true,
        ])->assertSuccessful();

        $this->assertFalse($user->fresh()->is_admin);
    }

    public function test_admin_command_cannot_revoke_the_last_admin(): void
    {
        $admin = User::factory()->admin()->create([
            'email' => 'only-admin@example.com',
        ]);

        $this->artisan('mypass:admin', [
            'email' => $admin->email,
            '--revoke' => true,
        ])->assertFailed();

        $this->assertTrue($admin->fresh()->is_admin);
    }

    public function test_backfill_last_active_command_fills_activity(): void
    {
        $user = User::factory()->create([
            'last_active_at' => null,
        ]);

        $this->artisan('mypass:backfill-last-active')->assertSuccessful();

        $this->assertNotNull($user->fresh()->last_active_at);
    }
}
