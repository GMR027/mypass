<x-admin.layout :title="__('Resumen')">
    <div class="mb-7 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
            <p class="mp-eyebrow">{{ __('Administración') }}</p>
            <h1 class="mp-title-lg mt-2">{{ __('Resumen de la plataforma') }}</h1>
            <p class="mp-body mt-2 max-w-2xl">{{ __('Usuarios, actividad, almacenamiento y avisos. Solo metadatos: el contenido de las bóvedas no se muestra aquí.') }}</p>
        </div>
        <div class="flex flex-wrap gap-2">
            <a href="{{ route('admin.users.index') }}" class="mp-btn mp-btn-secondary mp-btn-sm">
                <x-icon name="group" class="text-[19px]" />
                {{ __('Usuarios') }}
            </a>
            <a href="{{ route('admin.announcements.create') }}" class="mp-btn mp-btn-primary mp-btn-sm">
                <x-icon name="campaign" class="text-[19px]" />
                {{ __('Nuevo aviso') }}
            </a>
        </div>
    </div>

    <div class="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <div class="mp-stat-card">
            <span class="mp-icon-tile"><x-icon name="group" /></span>
            <p class="mt-3 text-[28px] font-bold leading-none tracking-tight">{{ number_format($totalUsers) }}</p>
            <p class="mt-1 text-[13px] font-semibold text-on-surface-variant">{{ __('Usuarios') }}</p>
            <p class="mt-1 text-xs text-on-surface-variant">{{ __(':count verificados', ['count' => number_format($verifiedUsers)]) }}</p>
        </div>
        <div class="mp-stat-card">
            <span class="mp-icon-tile"><x-icon name="person_add" /></span>
            <p class="mt-3 text-[28px] font-bold leading-none tracking-tight">{{ number_format($newUsers) }}</p>
            <p class="mt-1 text-[13px] font-semibold text-on-surface-variant">{{ __('Nuevos en 30 días') }}</p>
        </div>
        <div class="mp-stat-card">
            <span class="mp-icon-tile"><x-icon name="bolt" /></span>
            <p class="mt-3 text-[28px] font-bold leading-none tracking-tight">{{ number_format($activeUsers) }}</p>
            <p class="mt-1 text-[13px] font-semibold text-on-surface-variant">{{ __('Activos en 30 días') }}</p>
        </div>
        <div class="mp-stat-card">
            <span class="mp-icon-tile"><x-icon name="database" /></span>
            <p class="mt-3 text-[28px] font-bold leading-none tracking-tight">{{ \App\Support\Format::bytes($storageBytes) }}</p>
            <p class="mt-1 text-[13px] font-semibold text-on-surface-variant">{{ __('Almacenamiento') }}</p>
            <p class="mt-1 text-xs text-on-surface-variant">{{ __(':count elementos', ['count' => number_format($itemCount)]) }}</p>
        </div>
    </div>

    <div class="mt-3 grid grid-cols-2 gap-3 lg:grid-cols-4">
        <div class="mp-card p-4">
            <div class="flex items-center justify-between">
                <span class="text-[13px] font-semibold text-on-surface-variant">{{ __('Suspendidos') }}</span>
                <x-icon name="block" class="text-[19px] text-outline" />
            </div>
            <p class="mt-2 text-[24px] font-bold leading-none">{{ number_format($suspendedUsers) }}</p>
        </div>
        <div class="mp-card p-4">
            <div class="flex items-center justify-between">
                <span class="text-[13px] font-semibold text-on-surface-variant">{{ __('Administradores') }}</span>
                <x-icon name="admin_panel_settings" class="text-[19px] text-outline" />
            </div>
            <p class="mt-2 text-[24px] font-bold leading-none">{{ number_format($adminUsers) }}</p>
        </div>
        <div class="mp-card p-4">
            <div class="flex items-center justify-between">
                <span class="text-[13px] font-semibold text-on-surface-variant">{{ __('Avisos enviados') }}</span>
                <x-icon name="campaign" class="text-[19px] text-outline" />
            </div>
            <p class="mt-2 text-[24px] font-bold leading-none">{{ number_format($sentAnnouncements) }}</p>
        </div>
        <div class="mp-card p-4">
            <div class="flex items-center justify-between">
                <span class="text-[13px] font-semibold text-on-surface-variant">{{ __('Auditoría') }}</span>
                <a href="{{ route('admin.audit.index') }}" class="text-[13px] font-bold text-primary hover:underline">{{ __('Ver') }}</a>
            </div>
            <p class="mt-2 text-[13px] text-on-surface-variant">{{ __('Cada acción del panel queda registrada.') }}</p>
        </div>
    </div>

    <div class="mt-5 grid gap-4 lg:grid-cols-[minmax(0,1.5fr)_minmax(0,1fr)]">
        <section class="mp-card">
            <div class="flex items-center justify-between gap-3 border-b border-outline-variant/40 p-5">
                <h2 class="mp-title-sm">{{ __('Registros recientes') }}</h2>
                <a href="{{ route('admin.users.index') }}" class="text-sm font-bold text-primary hover:underline">{{ __('Ver todos') }}</a>
            </div>
            @if ($recentUsers->isEmpty())
                <p class="p-5 text-[15px] text-on-surface-variant">{{ __('Todavía no hay usuarios.') }}</p>
            @else
                <div class="overflow-x-auto">
                    <table class="w-full text-left text-sm">
                        <thead class="text-xs uppercase tracking-wide text-on-surface-variant">
                            <tr>
                                <th class="px-5 py-3 font-semibold">{{ __('Usuario') }}</th>
                                <th class="px-3 py-3 font-semibold">{{ __('Alta') }}</th>
                                <th class="px-3 py-3 font-semibold">{{ __('Bóveda') }}</th>
                                <th class="px-5 py-3 text-right font-semibold">{{ __('Almacenamiento') }}</th>
                            </tr>
                        </thead>
                        <tbody class="divide-y divide-outline-variant/30">
                            @foreach ($recentUsers as $user)
                                <tr class="hover:bg-surface-container-low/60">
                                    <td class="px-5 py-3">
                                        <a href="{{ route('admin.users.show', $user) }}" class="font-semibold text-on-surface hover:text-primary">
                                            {{ $user->name }}
                                        </a>
                                        <p class="text-xs text-on-surface-variant">{{ $user->email }}</p>
                                    </td>
                                    <td class="px-3 py-3 text-on-surface-variant">{{ $user->created_at?->format('d/m/Y') }}</td>
                                    <td class="px-3 py-3">
                                        <span class="mp-badge {{ $user->has_vault ? 'mp-badge-primary' : 'mp-badge-warning' }}">
                                            {{ $user->has_vault ? __('Sí') : __('Pendiente') }}
                                        </span>
                                    </td>
                                    <td class="px-5 py-3 text-right text-on-surface-variant">{{ \App\Support\Format::bytes((int) $user->storage_bytes) }}</td>
                                </tr>
                            @endforeach
                        </tbody>
                    </table>
                </div>
            @endif
        </section>

        <section class="mp-card">
            <div class="flex items-center justify-between gap-3 border-b border-outline-variant/40 p-5">
                <h2 class="mp-title-sm">{{ __('Avisos recientes') }}</h2>
                <a href="{{ route('admin.announcements.index') }}" class="text-sm font-bold text-primary hover:underline">{{ __('Ver todos') }}</a>
            </div>
            @if ($recentAnnouncements->isEmpty())
                <div class="p-5">
                    <p class="text-[15px] text-on-surface-variant">{{ __('Todavía no has enviado avisos.') }}</p>
                    <a href="{{ route('admin.announcements.create') }}" class="mp-btn mp-btn-primary mp-btn-sm mt-3">
                        <x-icon name="campaign" class="text-[18px]" />
                        {{ __('Crear el primero') }}
                    </a>
                </div>
            @else
                <ul class="divide-y divide-outline-variant/30">
                    @foreach ($recentAnnouncements as $announcement)
                        <li class="p-4">
                            <div class="flex items-start justify-between gap-3">
                                <p class="font-semibold text-on-surface">{{ $announcement->title_es }}</p>
                                <span class="mp-badge {{ $announcement->status === 'sent' ? 'mp-badge-primary' : ($announcement->status === 'cancelled' ? 'mp-badge-neutral' : 'mp-badge-warning') }}">
                                    {{ $statusLabels[$announcement->status] ?? $announcement->status }}
                                </span>
                            </div>
                            <p class="mt-1 text-xs text-on-surface-variant">
                                {{ $announcement->sent_count }} / {{ $announcement->audience_count }} · {{ $announcement->created_at?->diffForHumans() }}
                            </p>
                        </li>
                    @endforeach
                </ul>
            @endif
        </section>
    </div>
</x-admin.layout>
