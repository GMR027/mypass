<x-admin.layout :title="__('Avisos')">
    @php
        $audienceLabels = [
            \App\Models\Announcement::AUDIENCE_ALL => __('Todos los verificados'),
            \App\Models\Announcement::AUDIENCE_ANDROID => __('Solo Android'),
            \App\Models\Announcement::AUDIENCE_WEB_PUSH => __('Solo Web Push'),
        ];
        $statusLabels = [
            \App\Models\Announcement::STATUS_QUEUED => __('En cola'),
            \App\Models\Announcement::STATUS_SENDING => __('Enviando'),
            \App\Models\Announcement::STATUS_SENT => __('Enviado'),
            \App\Models\Announcement::STATUS_CANCELLED => __('Cancelado'),
        ];
    @endphp

    <div class="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
            <p class="mp-eyebrow">{{ __('Comunicación') }}</p>
            <h1 class="mp-title-lg mt-2">{{ __('Avisos') }}</h1>
            <p class="mp-body mt-2 max-w-2xl">{{ __('Mensajes para la campana y Web Push. Se envían por lotes y puedes cancelar los que aún no terminan.') }}</p>
        </div>
        <a href="{{ route('admin.announcements.create') }}" class="mp-btn mp-btn-primary self-start">
            <x-icon name="campaign" class="text-[21px]" />
            {{ __('Nuevo aviso') }}
        </a>
    </div>

    <section class="mp-card overflow-hidden">
        @if ($announcements->isEmpty())
            <div class="mp-empty p-8">
                <span class="flex h-14 w-14 items-center justify-center rounded-full bg-surface-container-high text-outline">
                    <x-icon name="campaign" class="text-[28px]" />
                </span>
                <h2 class="mp-title-sm mt-4">{{ __('Todavía no hay avisos') }}</h2>
                <p class="mp-hint mt-2">{{ __('Crea el primero para avisar de una novedad, un mantenimiento o un cambio importante.') }}</p>
            </div>
        @else
            <div class="overflow-x-auto">
                <table class="w-full text-left text-sm">
                    <thead class="border-b border-outline-variant/40 bg-surface-container-low/60 text-xs uppercase tracking-wide text-on-surface-variant">
                        <tr>
                            <th class="px-5 py-3 font-semibold">{{ __('Aviso') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Audiencia') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Estado') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Progreso') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Creado') }}</th>
                            <th class="px-5 py-3 text-right font-semibold">{{ __('Acción') }}</th>
                        </tr>
                    </thead>
                    <tbody class="divide-y divide-outline-variant/30">
                        @foreach ($announcements as $announcement)
                            <tr class="align-top hover:bg-surface-container-low/60">
                                <td class="px-5 py-4">
                                    <p class="font-semibold text-on-surface">{{ $announcement->title_es }}</p>
                                    <p class="mt-0.5 line-clamp-2 max-w-md text-xs text-on-surface-variant">{{ $announcement->body_es }}</p>
                                    <p class="mt-1 text-[11px] text-outline">{{ __('por :name', ['name' => $announcement->admin?->name ?? __('Sistema')]) }}</p>
                                </td>
                                <td class="px-3 py-4 text-on-surface-variant">{{ $audienceLabels[$announcement->audience] ?? $announcement->audience }}</td>
                                <td class="px-3 py-4">
                                    <span @class([
                                        'mp-badge',
                                        'mp-badge-primary' => $announcement->status === \App\Models\Announcement::STATUS_SENT,
                                        'mp-badge-warning' => in_array($announcement->status, [\App\Models\Announcement::STATUS_QUEUED, \App\Models\Announcement::STATUS_SENDING], true),
                                        'mp-badge-neutral' => $announcement->status === \App\Models\Announcement::STATUS_CANCELLED,
                                    ])>
                                        {{ $statusLabels[$announcement->status] ?? $announcement->status }}
                                    </span>
                                    @if ($announcement->failed_count > 0)
                                        <p class="mt-1 text-xs text-on-error-container">{{ __(':count fallos', ['count' => $announcement->failed_count]) }}</p>
                                    @endif
                                </td>
                                <td class="px-3 py-4">
                                    <p class="font-semibold text-on-surface">{{ $announcement->sent_count }} / {{ $announcement->audience_count }}</p>
                                    <div class="mt-1 h-1.5 w-28 overflow-hidden rounded-full bg-surface-container-high">
                                        @php($progress = $announcement->audience_count > 0 ? min(100, round($announcement->sent_count / $announcement->audience_count * 100)) : 0)
                                        <div class="h-full rounded-full bg-primary" style="width: {{ $progress }}%"></div>
                                    </div>
                                </td>
                                <td class="px-3 py-4 text-on-surface-variant">
                                    {{ $announcement->created_at?->diffForHumans() }}
                                    @if ($announcement->sent_at)
                                        <p class="text-xs text-outline">{{ __('Terminado :time', ['time' => $announcement->sent_at->diffForHumans()]) }}</p>
                                    @endif
                                </td>
                                <td class="px-5 py-4 text-right">
                                    @if ($announcement->isCancellable())
                                        <form method="POST" action="{{ route('admin.announcements.cancel', $announcement) }}">
                                            @csrf
                                            <button type="submit" class="mp-btn mp-btn-danger mp-btn-sm"
                                                    data-confirm="{{ __('¿Cancelar lo que falta de este aviso?') }}">
                                                {{ __('Cancelar') }}
                                            </button>
                                        </form>
                                    @else
                                        <span class="text-xs text-outline">—</span>
                                    @endif
                                </td>
                            </tr>
                        @endforeach
                    </tbody>
                </table>
            </div>

            <div class="border-t border-outline-variant/40 p-4">
                {{ $announcements->links() }}
            </div>
        @endif
    </section>

    <div class="mp-alert mp-alert-info mt-5" role="note">
        <x-icon name="schedule" class="mt-0.5 text-[21px]" />
        <p>{{ __('El envío avanza con un proceso cada minuto. Si el aviso queda en cola, se procesará en el siguiente lote.') }}</p>
    </div>
</x-admin.layout>
