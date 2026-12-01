<x-admin.layout :title="$user->name">
    @php
        $typeLabels = [
            \App\Models\VaultItem::TYPE_DOCUMENT => __('Documentos'),
            \App\Models\VaultItem::TYPE_TICKET => __('Boletos y pases'),
            \App\Models\VaultItem::TYPE_CARD => __('Tarjetas y pases'),
            \App\Models\VaultItem::TYPE_CREDENTIAL => __('Credenciales'),
            \App\Models\VaultItem::TYPE_MEDICAL_CARD => __('Carnets médicos'),
            \App\Models\VaultItem::TYPE_INSURANCE => __('Seguros'),
            \App\Models\VaultItem::TYPE_OTHER => __('Otros'),
        ];
    @endphp

    <div class="mb-6">
        <a href="{{ route('admin.users.index') }}" class="inline-flex items-center gap-1.5 text-sm font-semibold text-primary hover:underline">
            <x-icon name="arrow_back" class="text-[18px]" />
            {{ __('Volver a usuarios') }}
        </a>
    </div>

    <div class="mp-card mp-card-pad">
        <div class="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
            <div class="flex items-start gap-4">
                <span class="flex h-14 w-14 shrink-0 items-center justify-center overflow-hidden rounded-2xl bg-primary text-xl font-bold uppercase text-on-primary">
                    @if ($user->avatar_url)
                        <img src="{{ $user->avatar_url }}" alt="" class="h-full w-full object-cover">
                    @else
                        {{ mb_substr($user->name ?: $user->email, 0, 1) }}
                    @endif
                </span>
                <div class="min-w-0">
                    <h1 class="mp-title-md break-words">{{ $user->name }}</h1>
                    <p class="mp-hint mt-1 break-all">{{ $user->email }}</p>
                    <div class="mt-3 flex flex-wrap gap-1.5">
                        @if ($user->suspended_at)
                            <span class="mp-badge mp-badge-danger">{{ __('Suspendido') }}</span>
                        @elseif (! $user->email_verified_at)
                            <span class="mp-badge mp-badge-warning">{{ __('Sin verificar') }}</span>
                        @else
                            <span class="mp-badge mp-badge-primary">{{ __('Activo') }}</span>
                        @endif
                        @if ($user->is_admin)
                            <span class="mp-badge mp-badge-neutral">{{ __('Administrador') }}</span>
                        @endif
                        <span class="mp-badge {{ $hasVault ? 'mp-badge-primary' : 'mp-badge-warning' }}">
                            {{ $hasVault ? __('Bóveda configurada') : __('Bóveda pendiente') }}
                        </span>
                    </div>
                </div>
            </div>
            <div class="text-sm text-on-surface-variant sm:text-right">
                <p>{{ __('Cuenta #:id', ['id' => $user->id]) }}</p>
                <p>{{ __('Alta :date', ['date' => $user->created_at?->format('d/m/Y H:i')]) }}</p>
                <p>{{ __('Última actividad: :time', ['time' => $user->last_active_at?->diffForHumans() ?? __('sin registro')]) }}</p>
            </div>
        </div>
    </div>

    <div class="mt-4 grid gap-4 lg:grid-cols-2">
        <section class="mp-card mp-card-pad">
            <h2 class="mp-title-sm">{{ __('Datos de la cuenta') }}</h2>
            <dl class="mt-4 grid gap-3 text-sm sm:grid-cols-2">
                <div>
                    <dt class="font-semibold text-on-surface-variant">{{ __('Correo verificado') }}</dt>
                    <dd class="mt-0.5 text-on-surface">{{ $user->email_verified_at?->format('d/m/Y H:i') ?? __('No') }}</dd>
                </div>
                <div>
                    <dt class="font-semibold text-on-surface-variant">{{ __('Segundo factor TOTP') }}</dt>
                    <dd class="mt-0.5 text-on-surface">{{ $user->two_factor_confirmed_at ? __('Activado') : __('Desactivado') }}</dd>
                </div>
                <div>
                    <dt class="font-semibold text-on-surface-variant">{{ __('Recuperación por correo') }}</dt>
                    <dd class="mt-0.5 text-on-surface">{{ $emailRecoveryEnabled ? __('Activada') : __('Desactivada') }}</dd>
                </div>
                <div>
                    <dt class="font-semibold text-on-surface-variant">{{ __('Código por correo al entrar') }}</dt>
                    <dd class="mt-0.5 text-on-surface">{{ $user->email_two_factor_enabled ? __('Activado') : __('Desactivado') }}</dd>
                </div>
                <div>
                    <dt class="font-semibold text-on-surface-variant">{{ __('Idioma') }}</dt>
                    <dd class="mt-0.5 text-on-surface">{{ $user->locale }}</dd>
                </div>
                <div>
                    <dt class="font-semibold text-on-surface-variant">{{ __('Grupo de edad') }}</dt>
                    <dd class="mt-0.5 text-on-surface">{{ $user->age_group }}</dd>
                </div>
                <div>
                    <dt class="font-semibold text-on-surface-variant">{{ __('Modo fácil') }}</dt>
                    <dd class="mt-0.5 text-on-surface">{{ $user->usesEasyMode() ? __('Sí') : __('No') }}</dd>
                </div>
                <div>
                    <dt class="font-semibold text-on-surface-variant">{{ __('Modo simple') }}</dt>
                    <dd class="mt-0.5 text-on-surface">{{ $user->simple_mode ? __('Sí') : __('No') }}</dd>
                </div>
            </dl>
        </section>

        <section class="mp-card mp-card-pad">
            <h2 class="mp-title-sm">{{ __('Uso de la bóveda') }}</h2>
            <div class="mt-4 grid grid-cols-2 gap-3">
                <div class="rounded-xl bg-surface-container-low p-3">
                    <p class="text-xs font-semibold uppercase tracking-wide text-on-surface-variant">{{ __('Almacenamiento') }}</p>
                    <p class="mt-1 text-xl font-bold">{{ \App\Support\Format::bytes($storageBytes) }}</p>
                </div>
                <div class="rounded-xl bg-surface-container-low p-3">
                    <p class="text-xs font-semibold uppercase tracking-wide text-on-surface-variant">{{ __('Elementos') }}</p>
                    <p class="mt-1 text-xl font-bold">{{ number_format($user->active_items_count) }}</p>
                </div>
                <div class="rounded-xl bg-surface-container-low p-3">
                    <p class="text-xs font-semibold uppercase tracking-wide text-on-surface-variant">{{ __('Dispositivos') }}</p>
                    <p class="mt-1 text-xl font-bold">{{ number_format($user->active_devices_count) }}</p>
                </div>
                <div class="rounded-xl bg-surface-container-low p-3">
                    <p class="text-xs font-semibold uppercase tracking-wide text-on-surface-variant">{{ __('Contactos') }}</p>
                    <p class="mt-1 text-xl font-bold">{{ number_format($user->contacts_count) }}</p>
                </div>
            </div>

            <h3 class="mt-5 text-sm font-semibold text-on-surface">{{ __('Elementos por tipo') }}</h3>
            @if ($itemCounts->isEmpty())
                <p class="mp-hint mt-2">{{ __('Sin elementos.') }}</p>
            @else
                <ul class="mt-2 space-y-1.5 text-sm">
                    @foreach ($itemTypes as $type)
                        <li class="flex items-center justify-between gap-3">
                            <span class="text-on-surface-variant">{{ $typeLabels[$type] ?? $type }}</span>
                            <span class="font-semibold text-on-surface">{{ number_format((int) ($itemCounts[$type] ?? 0)) }}</span>
                        </li>
                    @endforeach
                </ul>
            @endif
        </section>
    </div>

    <section class="mp-card mt-4">
        <div class="border-b border-outline-variant/40 p-5">
            <h2 class="mp-title-sm">{{ __('Dispositivos') }}</h2>
            <p class="mp-hint mt-1">{{ __('Puedes revocar un dispositivo perdido o comprometido. El usuario tendrá que vincularlo de nuevo.') }}</p>
        </div>
        @if ($user->devices->isEmpty())
            <p class="p-5 text-[15px] text-on-surface-variant">{{ __('Sin dispositivos registrados.') }}</p>
        @else
            <div class="overflow-x-auto">
                <table class="w-full text-left text-sm">
                    <thead class="border-b border-outline-variant/40 text-xs uppercase tracking-wide text-on-surface-variant">
                        <tr>
                            <th class="px-5 py-3 font-semibold">{{ __('Dispositivo') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Plataforma') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Versión') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Última conexión') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Estado') }}</th>
                            <th class="px-5 py-3 text-right font-semibold">{{ __('Acción') }}</th>
                        </tr>
                    </thead>
                    <tbody class="divide-y divide-outline-variant/30">
                        @foreach ($user->devices as $device)
                            <tr class="align-middle">
                                <td class="px-5 py-3 font-semibold text-on-surface">{{ $device->name }}</td>
                                <td class="px-3 py-3 text-on-surface-variant">{{ $device->platform }}</td>
                                <td class="px-3 py-3 text-on-surface-variant">{{ $device->app_version ?: '—' }}</td>
                                <td class="px-3 py-3 text-on-surface-variant">{{ $device->last_seen_at?->diffForHumans() ?? '—' }}</td>
                                <td class="px-3 py-3">
                                    @if ($device->revoked_at)
                                        <span class="mp-badge mp-badge-neutral">{{ __('Revocado') }}</span>
                                    @else
                                        <span class="mp-badge mp-badge-primary">{{ __('Activo') }}</span>
                                    @endif
                                </td>
                                <td class="px-5 py-3 text-right">
                                    @if (! $device->revoked_at)
                                        <form method="POST" action="{{ route('admin.users.devices.revoke', [$user, $device]) }}" class="inline">
                                            @csrf
                                            <button type="submit" class="mp-btn mp-btn-danger mp-btn-sm"
                                                    data-confirm="{{ __('¿Revocar este dispositivo?') }}">
                                                {{ __('Revocar') }}
                                            </button>
                                        </form>
                                    @endif
                                </td>
                            </tr>
                        @endforeach
                    </tbody>
                </table>
            </div>
        @endif
    </section>

    <section class="mp-card mp-card-pad mt-4">
        <h2 class="mp-title-sm">{{ __('Acciones de soporte') }}</h2>
        <p class="mp-hint mt-1">{{ __('Las acciones quedan registradas en la auditoría con tu cuenta y la fecha.') }}</p>

        <div class="mt-5 grid gap-4 md:grid-cols-2">
            <div class="rounded-xl border border-outline-variant/60 bg-surface-container-low p-4">
                <h3 class="font-semibold text-on-surface">{{ __('Acceso y seguridad') }}</h3>
                <div class="mt-3 flex flex-wrap gap-2">
                    @if (! $user->email_verified_at)
                        <form method="POST" action="{{ route('admin.users.resend-verification', $user) }}">
                            @csrf
                            <button type="submit" class="mp-btn mp-btn-secondary mp-btn-sm">
                                <x-icon name="mark_email_read" class="text-[18px]" />
                                {{ __('Reenviar verificación') }}
                            </button>
                        </form>
                    @endif

                    <form method="POST" action="{{ route('admin.users.password-reset', $user) }}">
                        @csrf
                        <button type="submit" class="mp-btn mp-btn-secondary mp-btn-sm"
                                data-confirm="{{ __('¿Enviar un enlace de restablecimiento de contraseña?') }}">
                            <x-icon name="lock_reset" class="text-[18px]" />
                            {{ __('Restablecer contraseña') }}
                        </button>
                    </form>

                    @if ($user->two_factor_confirmed_at)
                        <form method="POST" action="{{ route('admin.users.two-factor-reset', $user) }}">
                            @csrf
                            <button type="submit" class="mp-btn mp-btn-secondary mp-btn-sm"
                                    data-confirm="{{ __('Se enviará al usuario un enlace para desactivar su segundo factor.') }}">
                                <x-icon name="vpn_key" class="text-[18px]" />
                                {{ __('Solicitar reset de 2FA') }}
                            </button>
                        </form>
                    @endif

                    <form method="POST" action="{{ route('admin.users.revoke-sessions', $user) }}">
                        @csrf
                        <button type="submit" class="mp-btn mp-btn-quiet mp-btn-sm"
                                data-confirm="{{ __('Se cerrarán todas las sesiones web y tokens de la API.') }}">
                            <x-icon name="logout" class="text-[18px]" />
                            {{ __('Cerrar sesiones') }}
                        </button>
                    </form>
                </div>
            </div>

            <div class="rounded-xl border border-outline-variant/60 bg-surface-container-low p-4">
                <h3 class="font-semibold text-on-surface">{{ __('Estado de la cuenta') }}</h3>
                @if ($user->suspended_at)
                    <p class="mp-hint mt-2">{{ __('La cuenta no puede entrar hasta que la reactives.') }}</p>
                    <form method="POST" action="{{ route('admin.users.reactivate', $user) }}" class="mt-3">
                        @csrf
                        <button type="submit" class="mp-btn mp-btn-primary mp-btn-sm">
                            <x-icon name="lock_open" class="text-[18px]" />
                            {{ __('Reactivar cuenta') }}
                        </button>
                    </form>
                @elseif ($isSelf)
                    <p class="mp-hint mt-2">{{ __('No puedes suspender tu propia cuenta.') }}</p>
                @elseif ($user->is_admin)
                    <p class="mp-hint mt-2">{{ __('No puedes suspender a otro administrador.') }}</p>
                @else
                    <form method="POST" action="{{ route('admin.users.suspend', $user) }}" class="mt-3 space-y-2">
                        @csrf
                        <label for="reason" class="mp-label">{{ __('Motivo') }}</label>
                        <input id="reason" name="reason" required maxlength="500" class="mp-input mp-input-sm"
                               placeholder="{{ __('Ej. solicitud del usuario, abuso, seguridad') }}">
                        <button type="submit" class="mp-btn mp-btn-danger mp-btn-sm"
                                data-confirm="{{ __('¿Suspender esta cuenta? El usuario no podrá entrar.') }}">
                            <x-icon name="block" class="text-[18px]" />
                            {{ __('Suspender cuenta') }}
                        </button>
                    </form>
                @endif
            </div>
        </div>
    </section>

    <section class="mp-card mt-4">
        <div class="border-b border-outline-variant/40 p-5">
            <h2 class="mp-title-sm">{{ __('Actividad administrativa reciente') }}</h2>
        </div>
        @if ($recentAudit->isEmpty())
            <p class="p-5 text-[15px] text-on-surface-variant">{{ __('Sin acciones registradas para esta cuenta.') }}</p>
        @else
            <ul class="divide-y divide-outline-variant/30">
                @foreach ($recentAudit as $log)
                    <li class="flex flex-col gap-1 p-4 text-sm sm:flex-row sm:items-start sm:justify-between">
                        <div>
                            <p class="font-semibold text-on-surface">{{ $log->action }}</p>
                            <p class="text-xs text-on-surface-variant">
                                {{ $log->admin?->name ?? __('Sistema') }} · {{ $log->created_at?->format('d/m/Y H:i') }}
                            </p>
                        </div>
                        @if ($log->metadata)
                            <code class="max-w-full overflow-hidden text-ellipsis whitespace-nowrap rounded bg-surface-container-low px-2 py-1 text-xs text-on-surface-variant sm:max-w-[45%]">
                                {{ \Illuminate\Support\Str::limit(json_encode($log->metadata, JSON_UNESCAPED_UNICODE), 160) }}
                            </code>
                        @endif
                    </li>
                @endforeach
            </ul>
        @endif
    </section>
</x-admin.layout>
