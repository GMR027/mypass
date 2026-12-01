<?php

namespace Tests\Feature;

use App\Models\Announcement;
use App\Models\Device;
use App\Models\PushSubscription;
use App\Models\User;
use App\Models\UserNotification;
use App\Services\AnnouncementService;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Tests\TestCase;

class AnnouncementTest extends TestCase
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

    /**
     * @param  array<string, mixed>  $overrides
     */
    private function announcement(User $admin, array $overrides = []): Announcement
    {
        return Announcement::create(array_merge([
            'admin_id' => $admin->id,
            'title_es' => 'Novedad importante',
            'body_es' => 'Este es el mensaje en español.',
            'title_en' => 'Important update',
            'body_en' => 'This is the English message.',
            'url' => '/notifications',
            'audience' => Announcement::AUDIENCE_ALL,
            'status' => Announcement::STATUS_QUEUED,
            'max_user_id' => (int) User::query()->max('id'),
        ], $overrides));
    }

    public function test_admin_can_create_an_announcement(): void
    {
        $admin = $this->admin();
        User::factory()->count(2)->create();
        User::factory()->unverified()->create();
        User::factory()->suspended()->create();

        $this->actingAs($admin)
            ->post(route('admin.announcements.store'), [
                'title_es' => 'Mantenimiento',
                'body_es' => 'El servicio se actualizará esta noche.',
                'title_en' => 'Maintenance',
                'body_en' => 'The service will be updated tonight.',
                'url' => '/notifications',
                'audience' => Announcement::AUDIENCE_ALL,
            ])
            ->assertRedirect(route('admin.announcements.index'));

        $announcement = Announcement::query()->firstOrFail();
        $this->assertSame(Announcement::STATUS_QUEUED, $announcement->status);
        $this->assertSame(3, $announcement->audience_count);
        $this->assertDatabaseHas('admin_audit_logs', [
            'admin_id' => $admin->id,
            'action' => 'announcement.queued',
        ]);
    }

    public function test_external_urls_are_rejected(): void
    {
        $admin = $this->admin();

        $this->actingAs($admin)
            ->from(route('admin.announcements.create'))
            ->post(route('admin.announcements.store'), [
                'title_es' => 'Aviso',
                'body_es' => 'Mensaje',
                'title_en' => 'Notice',
                'body_en' => 'Message',
                'url' => 'https://example.com/phishing',
                'audience' => Announcement::AUDIENCE_ALL,
            ])
            ->assertRedirect(route('admin.announcements.create'))
            ->assertSessionHasErrors('url');

        $this->assertSame(0, Announcement::query()->count());
    }

    public function test_preview_sends_only_to_the_admin(): void
    {
        $admin = $this->admin();
        $other = User::factory()->create();

        $this->actingAs($admin)
            ->post(route('admin.announcements.preview'), [
                'title_es' => 'Prueba',
                'body_es' => 'Mensaje de prueba.',
                'title_en' => 'Test',
                'body_en' => 'Test message.',
                'audience' => Announcement::AUDIENCE_ALL,
            ])
            ->assertRedirect();

        $this->assertSame(0, Announcement::query()->count());
        $this->assertDatabaseHas('user_notifications', [
            'user_id' => $admin->id,
            'type' => 'announcement',
        ]);
        $this->assertDatabaseMissing('user_notifications', [
            'user_id' => $other->id,
            'type' => 'announcement',
        ]);
    }

    public function test_sender_skips_unverified_and_suspended_and_is_idempotent(): void
    {
        $admin = $this->admin();
        $first = User::factory()->create();
        $second = User::factory()->create();
        User::factory()->unverified()->create();
        User::factory()->suspended()->create();

        $announcement = $this->announcement($admin);

        $this->artisan('mypass:send-announcements', ['--limit' => 1])->assertSuccessful();
        $this->artisan('mypass:send-announcements', ['--limit' => 1])->assertSuccessful();
        $this->artisan('mypass:send-announcements', ['--limit' => 1])->assertSuccessful();

        $announcement->refresh();
        $this->assertSame(Announcement::STATUS_SENT, $announcement->status);
        $this->assertSame(3, $announcement->sent_count);
        $this->assertSame(3, UserNotification::query()->where('type', 'announcement')->count());
        $this->assertDatabaseHas('user_notifications', [
            'user_id' => $admin->id,
            'type' => 'announcement',
        ]);
        $this->assertDatabaseHas('user_notifications', [
            'user_id' => $first->id,
            'type' => 'announcement',
        ]);
        $this->assertDatabaseHas('user_notifications', [
            'user_id' => $second->id,
            'type' => 'announcement',
        ]);
    }

    public function test_announcement_uses_the_user_locale(): void
    {
        $admin = $this->admin();
        $user = User::factory()->create(['locale' => 'en']);

        $this->announcement($admin);
        $this->artisan('mypass:send-announcements')->assertSuccessful();

        $notification = UserNotification::query()
            ->where('user_id', $user->id)
            ->where('type', 'announcement')
            ->firstOrFail();

        $this->assertSame('Important update', $notification->data['title']);
        $this->assertSame('This is the English message.', $notification->data['body']);
    }

    public function test_audience_filters_android_and_web_push(): void
    {
        $admin = $this->admin();
        $android = User::factory()->create();
        $web = User::factory()->create();
        User::factory()->create();

        Device::create([
            'user_id' => $android->id,
            'name' => 'Android',
            'platform' => 'android',
            'public_key' => 'public',
            'wrapped_master_key' => 'wrapped',
            'last_seen_at' => now(),
        ]);

        PushSubscription::create([
            'user_id' => $web->id,
            'endpoint' => 'https://push.example.com/sub',
            'public_key' => 'public',
            'auth_token' => 'auth',
        ]);

        $service = app(AnnouncementService::class);

        $this->assertSame(1, $service->audienceCount(Announcement::AUDIENCE_ANDROID));
        $this->assertSame(1, $service->audienceCount(Announcement::AUDIENCE_WEB_PUSH));
        $this->assertSame(4, $service->audienceCount(Announcement::AUDIENCE_ALL));
    }

    public function test_cancelled_announcement_is_not_sent(): void
    {
        $admin = $this->admin();
        $announcement = $this->announcement($admin);

        $this->actingAs($admin)
            ->post(route('admin.announcements.cancel', $announcement))
            ->assertRedirect();

        $this->artisan('mypass:send-announcements')->assertSuccessful();

        $this->assertSame(Announcement::STATUS_CANCELLED, $announcement->fresh()->status);
        $this->assertSame(0, UserNotification::query()->where('type', 'announcement')->count());
        $this->assertDatabaseHas('admin_audit_logs', [
            'admin_id' => $admin->id,
            'action' => 'announcement.cancelled',
        ]);
    }
}
