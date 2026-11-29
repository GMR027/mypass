<?php

namespace Tests\Feature;

use App\Models\User;
use App\Models\VaultItem;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Tests\TestCase;

class PassCleanupTest extends TestCase
{
    use RefreshDatabase;

    public function test_old_passes_are_moved_to_the_trash_after_six_months(): void
    {
        $user = User::factory()->create();

        $oldPass = $this->item($user, VaultItem::TYPE_TICKET, now()->subMonths(7));
        $recentPass = $this->item($user, VaultItem::TYPE_CARD, now()->subMonths(5));
        $oldDocument = $this->item($user, VaultItem::TYPE_DOCUMENT, now()->subMonths(7));
        $transferredPass = $this->item($user, VaultItem::TYPE_TICKET, now()->subMonths(7), 'transferred');

        $this->artisan('mypass:purge-old-passes')
            ->expectsOutput('Pases antiguos movidos a la papelera: 1')
            ->assertSuccessful();

        $this->assertSoftDeleted('items', ['id' => $oldPass->id]);
        $this->assertDatabaseHas('items', ['id' => $recentPass->id, 'deleted_at' => null]);
        $this->assertDatabaseHas('items', ['id' => $oldDocument->id, 'deleted_at' => null]);
        $this->assertDatabaseHas('items', ['id' => $transferredPass->id, 'deleted_at' => null]);

        $this->artisan('mypass:purge-old-passes')
            ->expectsOutput('Pases antiguos movidos a la papelera: 0')
            ->assertSuccessful();
    }

    public function test_old_trash_is_purged_permanently(): void
    {
        $user = User::factory()->create();
        $oldTrash = $this->item($user, VaultItem::TYPE_TICKET, now()->subMonths(8));
        $recentTrash = $this->item($user, VaultItem::TYPE_TICKET, now()->subMonths(8));

        $oldTrash->delete();
        $oldTrash->forceFill(['deleted_at' => now()->subDays(31)])->save();
        $recentTrash->delete();
        $recentTrash->forceFill(['deleted_at' => now()->subDays(10)])->save();

        $this->artisan('mypass:purge-trash')
            ->expectsOutput('Elementos eliminados de la papelera: 1')
            ->assertSuccessful();

        $this->assertDatabaseMissing('items', ['id' => $oldTrash->id]);
        $this->assertDatabaseHas('items', ['id' => $recentTrash->id]);
    }

    private function item(User $user, string $type, \DateTimeInterface $expiresAt, string $state = 'active'): VaultItem
    {
        return VaultItem::create([
            'user_id' => $user->id,
            'type' => $type,
            'state' => $state,
            'encrypted_metadata' => 'cifrado',
            'version' => 1,
            'expires_at' => $expiresAt,
        ]);
    }
}
