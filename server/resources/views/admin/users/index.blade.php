<x-admin.layout :title="__('Usuarios')">
    <div class="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
            <p class="mp-eyebrow">{{ __('Soporte') }}</p>
            <h1 class="mp-title-lg mt-2">{{ __('Usuarios') }}</h1>
            <p class="mp-body mt-2 max-w-2xl">{{ __('Busca una cuenta para revisar sus metadatos, dispositivos y acciones de soporte.') }}</p>
        </div>
        <span class="mp-badge mp-badge-neutral self-start">
            <x-icon name="group" class="text-[17px]" />
            {{ __(':count cuentas', ['count' => number_format($users->total())]) }}
        </span>
    </div>

    <form method="GET" action="{{ route('admin.users.index') }}" class="mp-card mp-card-pad mb-5">
        <div class="grid gap-3 md:grid-cols-[minmax(0,1fr)_220px_auto] md:items-end">
            <div>
                <label for="q" class="mp-label">{{ __('Buscar') }}</label>
                <input id="q" name="q" value="{{ $search }}" type="search" class="mp-input mp-input-sm"
                       placeholder="{{ __('Correo o nombre') }}">
            </div>
            <div>
                <label for="filter" class="mp-label">{{ __('Filtro') }}</label>
                <select id="filter" name="filter" class="mp-select mp-input-sm">
                    <option value="">{{ __('Todos') }}</option>
                    <option value="unverified" @selected($filter === 'unverified')>{{ __('Sin verificar') }}</option>
                    <option value="no_vault" @selected($filter === 'no_vault')>{{ __('Sin bóveda') }}</option>
                    <option value="suspended" @selected($filter === 'suspended')>{{ __('Suspendidos') }}</option>
                    <option value="admins" @selected($filter === 'admins')>{{ __('Administradores') }}</option>
                </select>
            </div>
            <div class="flex gap-2">
                <button type="submit" class="mp-btn mp-btn-primary mp-btn-sm">
                    <x-icon name="search" class="text-[18px]" />
                    {{ __('Filtrar') }}
                </button>
                @if ($search !== '' || $filter !== '')
                    <a href="{{ route('admin.users.index') }}" class="mp-btn mp-btn-quiet mp-btn-sm">{{ __('Limpiar') }}</a>
                @endif
            </div>
        </div>
    </form>

    <section class="mp-card overflow-hidden">
        @if ($users->isEmpty())
            <div class="mp-empty p-8">
                <span class="flex h-14 w-14 items-center justify-center rounded-full bg-surface-container-high text-outline">
                    <x-icon name="search_off" class="text-[28px]" />
                </span>
                <h2 class="mp-title-sm mt-4">{{ __('No encontramos usuarios') }}</h2>
                <p class="mp-hint mt-2">{{ __('Prueba con otro correo, nombre o filtro.') }}</p>
            </div>
        @else
            <div class="overflow-x-auto">
                <table class="w-full text-left text-sm">
                    <thead class="border-b border-outline-variant/40 bg-surface-container-low/60 text-xs uppercase tracking-wide text-on-surface-variant">
                        <tr>
                            <th class="px-5 py-3 font-semibold">{{ __('Usuario') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Estado') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Seguridad') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Dispositivos') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Almacenamiento') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Última actividad') }}</th>
                            <th class="px-5 py-3 text-right font-semibold">{{ __('Abrir') }}</th>
                        </tr>
                    </thead>
                    <tbody class="divide-y divide-outline-variant/30">
                        @foreach ($users as $user)
                            <tr class="align-top hover:bg-surface-container-low/60">
                                <td class="px-5 py-4">
                                    <a href="{{ route('admin.users.show', $user) }}" class="font-semibold text-on-surface hover:text-primary">
                                        {{ $user->name }}
                                    </a>
                                    <p class="text-xs text-on-surface-variant">{{ $user->email }}</p>
                                    <p class="mt-1 text-[11px] uppercase tracking-wide text-outline">#{{ $user->id }} · {{ $user->created_at?->format('d/m/Y') }}</p>
                                </td>
                                <td class="px-3 py-4">
                                    <div class="flex flex-wrap gap-1">
                                        @if ($user->suspended_at)
                                            <span class="mp-badge mp-badge-danger">{{ __('Suspendido') }}</span>
                                        @elseif (! $user->email_verified_at)
                                            <span class="mp-badge mp-badge-warning">{{ __('Sin verificar') }}</span>
                                        @else
                                            <span class="mp-badge mp-badge-primary">{{ __('Activo') }}</span>
                                        @endif
                                        @if ($user->is_admin)
                                            <span class="mp-badge mp-badge-neutral">{{ __('Admin') }}</span>
                                        @endif
                                        @if ($user->has_vault)
                                            <span class="mp-badge mp-badge-neutral">{{ __('Bóveda') }}</span>
                                        @else
                                            <span class="mp-badge mp-badge-warning">{{ __('Sin bóveda') }}</span>
                                        @endif
                                    </div>
                                </td>
                                <td class="px-3 py-4">
                                    <div class="space-y-1 text-xs text-on-surface-variant">
                                        <p>{{ $user->two_factor_confirmed_at ? __('TOTP activo') : __('Sin TOTP') }}</p>
                                        <p>{{ $user->email_recovery_enabled ? __('Recuperación por correo') : __('Sin recuperación') }}</p>
                                    </div>
                                </td>
                                <td class="px-3 py-4 text-on-surface-variant">{{ $user->active_devices_count }}</td>
                                <td class="px-3 py-4 text-on-surface-variant">{{ \App\Support\Format::bytes((int) $user->storage_bytes) }}</td>
                                <td class="px-3 py-4 text-on-surface-variant">
                                    {{ $user->last_active_at?->diffForHumans() ?? __('Sin registro') }}
                                </td>
                                <td class="px-5 py-4 text-right">
                                    <a href="{{ route('admin.users.show', $user) }}" class="mp-btn mp-btn-quiet mp-btn-sm">
                                        {{ __('Ver') }}
                                    </a>
                                </td>
                            </tr>
                        @endforeach
                    </tbody>
                </table>
            </div>

            <div class="border-t border-outline-variant/40 p-4">
                {{ $users->links() }}
            </div>
        @endif
    </section>
</x-admin.layout>
