<x-admin.layout :title="__('Auditoría')">
    <div class="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
            <p class="mp-eyebrow">{{ __('Seguridad') }}</p>
            <h1 class="mp-title-lg mt-2">{{ __('Auditoría del panel') }}</h1>
            <p class="mp-body mt-2 max-w-2xl">{{ __('Registro de las acciones administrativas. Se guarda quién actuó, sobre qué cuenta y cuándo.') }}</p>
        </div>
    </div>

    <form method="GET" action="{{ route('admin.audit.index') }}" class="mp-card mp-card-pad mb-5">
        <div class="flex flex-col gap-3 sm:flex-row sm:items-end">
            <div class="flex-1">
                <label for="action" class="mp-label">{{ __('Acción') }}</label>
                <select id="action" name="action" class="mp-select mp-input-sm">
                    <option value="">{{ __('Todas') }}</option>
                    @foreach ($actions as $availableAction)
                        <option value="{{ $availableAction }}" @selected($action === $availableAction)>{{ $availableAction }}</option>
                    @endforeach
                </select>
            </div>
            <div class="flex gap-2">
                <button type="submit" class="mp-btn mp-btn-primary mp-btn-sm">
                    <x-icon name="filter_alt" class="text-[18px]" />
                    {{ __('Filtrar') }}
                </button>
                @if ($action !== '')
                    <a href="{{ route('admin.audit.index') }}" class="mp-btn mp-btn-quiet mp-btn-sm">{{ __('Limpiar') }}</a>
                @endif
            </div>
        </div>
    </form>

    <section class="mp-card overflow-hidden">
        @if ($logs->isEmpty())
            <div class="mp-empty p-8">
                <span class="flex h-14 w-14 items-center justify-center rounded-full bg-surface-container-high text-outline">
                    <x-icon name="receipt_long" class="text-[28px]" />
                </span>
                <h2 class="mp-title-sm mt-4">{{ __('Sin acciones registradas') }}</h2>
                <p class="mp-hint mt-2">{{ __('Cuando uses el panel, las acciones aparecerán aquí.') }}</p>
            </div>
        @else
            <div class="overflow-x-auto">
                <table class="w-full text-left text-sm">
                    <thead class="border-b border-outline-variant/40 bg-surface-container-low/60 text-xs uppercase tracking-wide text-on-surface-variant">
                        <tr>
                            <th class="px-5 py-3 font-semibold">{{ __('Fecha') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Administrador') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Acción') }}</th>
                            <th class="px-3 py-3 font-semibold">{{ __('Cuenta objetivo') }}</th>
                            <th class="px-5 py-3 font-semibold">{{ __('Detalle') }}</th>
                        </tr>
                    </thead>
                    <tbody class="divide-y divide-outline-variant/30">
                        @foreach ($logs as $log)
                            <tr class="align-top hover:bg-surface-container-low/60">
                                <td class="whitespace-nowrap px-5 py-3 text-on-surface-variant">
                                    {{ $log->created_at?->format('d/m/Y H:i') }}
                                </td>
                                <td class="px-3 py-3">
                                    <p class="font-semibold text-on-surface">{{ $log->admin?->name ?? '—' }}</p>
                                    <p class="text-xs text-on-surface-variant">{{ $log->admin?->email }}</p>
                                </td>
                                <td class="px-3 py-3">
                                    <span class="mp-badge mp-badge-neutral">{{ $log->action }}</span>
                                </td>
                                <td class="px-3 py-3">
                                    @if ($log->targetUser)
                                        <a href="{{ route('admin.users.show', $log->targetUser) }}" class="font-semibold text-primary hover:underline">
                                            {{ $log->targetUser->email }}
                                        </a>
                                    @else
                                        <span class="text-on-surface-variant">—</span>
                                    @endif
                                </td>
                                <td class="px-5 py-3">
                                    @if ($log->metadata)
                                        <code class="block max-w-md overflow-hidden text-ellipsis whitespace-nowrap rounded bg-surface-container-low px-2 py-1 text-xs text-on-surface-variant">
                                            {{ \Illuminate\Support\Str::limit(json_encode($log->metadata, JSON_UNESCAPED_UNICODE), 200) }}
                                        </code>
                                    @else
                                        <span class="text-on-surface-variant">—</span>
                                    @endif
                                </td>
                            </tr>
                        @endforeach
                    </tbody>
                </table>
            </div>

            <div class="border-t border-outline-variant/40 p-4">
                {{ $logs->links() }}
            </div>
        @endif
    </section>
</x-admin.layout>
