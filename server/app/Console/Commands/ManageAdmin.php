<?php

namespace App\Console\Commands;

use App\Models\User;
use App\Services\AuditLogger;
use Illuminate\Console\Command;

class ManageAdmin extends Command
{
    protected $signature = 'mypass:admin
                            {email? : Correo de la cuenta}
                            {--revoke : Quitar permisos de administrador}
                            {--list : Listar administradores}';

    protected $description = 'Concede o revoca permisos de administrador del panel';

    public function handle(AuditLogger $audit): int
    {
        if ($this->option('list')) {
            $admins = User::query()->where('is_admin', true)->orderBy('email')->get();

            if ($admins->isEmpty()) {
                $this->warn('No hay administradores.');

                return self::SUCCESS;
            }

            $this->table(['ID', 'Nombre', 'Correo', 'Verificado'], $admins->map(fn (User $user) => [
                $user->id,
                $user->name,
                $user->email,
                $user->hasVerifiedEmail() ? 'sí' : 'no',
            ])->all());

            return self::SUCCESS;
        }

        $email = strtolower(trim((string) ($this->argument('email') ?: $this->ask('Correo de la cuenta'))));

        if ($email === '') {
            $this->error('Indica un correo.');

            return self::FAILURE;
        }

        $user = User::query()->where('email', $email)->first();

        if ($user === null) {
            $this->error("No existe una cuenta con el correo {$email}.");

            return self::FAILURE;
        }

        if ($this->option('revoke')) {
            if (! $user->is_admin) {
                $this->warn('Esa cuenta no es administradora.');

                return self::SUCCESS;
            }

            if (User::query()->where('is_admin', true)->count() <= 1) {
                $this->error('No puedes revocar al último administrador.');

                return self::FAILURE;
            }

            $user->forceFill(['is_admin' => false])->save();
            $audit->log($user, 'admin_revoked');
            $this->info("Permisos de administrador retirados a {$user->email}.");

            return self::SUCCESS;
        }

        if (! $user->hasVerifiedEmail()) {
            $user->forceFill(['email_verified_at' => now()])->save();
            $this->warn('La cuenta no tenía el correo verificado; se marcó como verificado.');
        }

        $user->forceFill(['is_admin' => true])->save();
        $audit->log($user, 'admin_granted');
        $this->info("{$user->email} ahora es administrador.");

        return self::SUCCESS;
    }
}
