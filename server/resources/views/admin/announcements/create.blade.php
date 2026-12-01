<x-admin.layout :title="__('Nuevo aviso')">
    @php
        $audienceLabels = [
            \App\Models\Announcement::AUDIENCE_ALL => __('Todos los verificados'),
            \App\Models\Announcement::AUDIENCE_ANDROID => __('Solo Android'),
            \App\Models\Announcement::AUDIENCE_WEB_PUSH => __('Solo Web Push'),
        ];
    @endphp

    <div class="mb-6">
        <a href="{{ route('admin.announcements.index') }}" class="inline-flex items-center gap-1.5 text-sm font-semibold text-primary hover:underline">
            <x-icon name="arrow_back" class="text-[18px]" />
            {{ __('Volver a avisos') }}
        </a>
    </div>

    <div class="grid gap-5 lg:grid-cols-[minmax(0,1.5fr)_minmax(0,1fr)] lg:items-start">
        <form method="POST" action="{{ route('admin.announcements.store') }}" class="mp-card mp-card-pad">
            @csrf

            <div>
                <p class="mp-eyebrow">{{ __('Comunicación') }}</p>
                <h1 class="mp-title-lg mt-2">{{ __('Nuevo aviso') }}</h1>
                <p class="mp-body mt-2">{{ __('Se mostrará en la campana y se enviará por Web Push a quienes lo tengan activo.') }}</p>
            </div>

            <div class="mt-6 grid gap-5 md:grid-cols-2">
                <div class="space-y-3">
                    <h2 class="font-semibold text-on-surface">{{ __('Español') }}</h2>
                    <div>
                        <label for="title_es" class="mp-label">{{ __('Título') }}</label>
                        <input id="title_es" name="title_es" value="{{ old('title_es') }}" required maxlength="160"
                               class="mp-input" placeholder="{{ __('Nueva función disponible') }}">
                        @error('title_es') <p class="mt-1 text-sm text-error">{{ $message }}</p> @enderror
                    </div>
                    <div>
                        <label for="body_es" class="mp-label">{{ __('Mensaje') }}</label>
                        <textarea id="body_es" name="body_es" required maxlength="1000" rows="5"
                                  class="mp-textarea" placeholder="{{ __('Cuéntale a las personas qué cambió y qué deben hacer.') }}">{{ old('body_es') }}</textarea>
                        @error('body_es') <p class="mt-1 text-sm text-error">{{ $message }}</p> @enderror
                    </div>
                </div>

                <div class="space-y-3">
                    <h2 class="font-semibold text-on-surface">{{ __('Inglés') }}</h2>
                    <div>
                        <label for="title_en" class="mp-label">{{ __('Título') }}</label>
                        <input id="title_en" name="title_en" value="{{ old('title_en') }}" required maxlength="160"
                               class="mp-input" placeholder="{{ __('New feature available') }}">
                        @error('title_en') <p class="mt-1 text-sm text-error">{{ $message }}</p> @enderror
                    </div>
                    <div>
                        <label for="body_en" class="mp-label">{{ __('Mensaje') }}</label>
                        <textarea id="body_en" name="body_en" required maxlength="1000" rows="5"
                                  class="mp-textarea" placeholder="{{ __('Tell people what changed and what to do.') }}">{{ old('body_en') }}</textarea>
                        @error('body_en') <p class="mt-1 text-sm text-error">{{ $message }}</p> @enderror
                    </div>
                </div>
            </div>

            <div class="mt-5 grid gap-4 md:grid-cols-2">
                <div>
                    <label for="url" class="mp-label">{{ __('Enlace (opcional)') }}</label>
                    <input id="url" name="url" value="{{ old('url') }}" maxlength="500"
                           class="mp-input" placeholder="/notifications">
                    <p class="mp-hint mt-1">{{ __('Solo rutas internas que empiecen con /. Por seguridad no se permiten enlaces externos.') }}</p>
                    @error('url') <p class="mt-1 text-sm text-error">{{ $message }}</p> @enderror
                </div>
                <div>
                    <label for="audience" class="mp-label">{{ __('Audiencia') }}</label>
                    <select id="audience" name="audience" class="mp-select">
                        @foreach ($audienceLabels as $audience => $label)
                            <option value="{{ $audience }}" @selected(old('audience', \App\Models\Announcement::AUDIENCE_ALL) === $audience)>
                                {{ $label }} ({{ number_format($audienceCounts[$audience] ?? 0) }})
                            </option>
                        @endforeach
                    </select>
                    <p class="mp-hint mt-1">{{ __('La audiencia se congela al crear el aviso. Se omiten cuentas suspendidas y sin verificar.') }}</p>
                    @error('audience') <p class="mt-1 text-sm text-error">{{ $message }}</p> @enderror
                </div>
            </div>

            <div class="mt-6 flex flex-col gap-2 sm:flex-row">
                <button type="submit" class="mp-btn mp-btn-primary"
                        data-confirm="{{ __('¿Encolar este aviso? Se enviará a la audiencia seleccionada.') }}">
                    <x-icon name="campaign" class="text-[21px]" />
                    {{ __('Encolar aviso') }}
                </button>
                <button type="submit" formaction="{{ route('admin.announcements.preview') }}" class="mp-btn mp-btn-secondary">
                    <x-icon name="send" class="text-[20px]" />
                    {{ __('Enviar prueba a mí') }}
                </button>
            </div>
        </form>

        <aside class="mp-card mp-card-pad lg:sticky lg:top-44">
            <p class="mp-eyebrow">{{ __('Vista previa') }}</p>
            <h2 class="mp-title-sm mt-2">{{ __('Así se verá en la campana') }}</h2>
            <div class="mt-4 rounded-xl border border-outline-variant/60 bg-surface-container-low p-4">
                <div class="flex items-start gap-3">
                    <span class="mp-icon-tile shrink-0">
                        <x-icon name="campaign" class="text-[23px]" />
                    </span>
                    <div class="min-w-0">
                        <h3 id="preview-title" class="font-semibold text-on-surface">{{ old('title_es', __('Título del aviso')) }}</h3>
                        <p id="preview-body" class="mp-body-sm mt-1">{{ old('body_es', __('Aquí aparecerá el mensaje que escribas en español.')) }}</p>
                        <span class="mp-btn mp-btn-secondary mp-btn-sm mt-3">
                            <x-icon name="arrow_forward" class="text-[18px]" />
                            {{ __('Ver aviso') }}
                        </span>
                    </div>
                </div>
            </div>
            <p class="mp-hint mt-3">{{ __('La prueba se envía solo a tu cuenta y no cuenta como campaña.') }}</p>
        </aside>
    </div>

    <script nonce="{{ $cspNonce }}">
        (function () {
            var title = document.getElementById('title_es');
            var body = document.getElementById('body_es');
            var previewTitle = document.getElementById('preview-title');
            var previewBody = document.getElementById('preview-body');

            function update() {
                if (!title || !body || !previewTitle || !previewBody) {
                    return;
                }

                previewTitle.textContent = title.value.trim() || {{ \Illuminate\Support\Js::from(__('Título del aviso')) }};
                previewBody.textContent = body.value.trim() || {{ \Illuminate\Support\Js::from(__('Aquí aparecerá el mensaje que escribas en español.')) }};
            }

            title?.addEventListener('input', update);
            body?.addEventListener('input', update);
        })();
    </script>
</x-admin.layout>
