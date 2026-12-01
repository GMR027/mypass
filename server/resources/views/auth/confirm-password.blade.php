<x-auth-shell :title="__('Confirma tu contraseña')">
    <div class="mb-6">
        <span class="mp-icon-tile-lg">
            <x-icon name="lock" class="text-[30px]" />
        </span>
        <h1 class="mp-title-lg mt-4">{{ __('Confirma tu contraseña') }}</h1>
        <p class="mp-body mt-2">{{ __('Antes de continuar con esta acción del panel de administración, confirma tu contraseña.') }}</p>
    </div>

    @if ($errors->any())
        <div class="mp-alert mp-alert-error mb-5" role="alert">
            <x-icon name="error" class="mt-0.5 text-[22px]" />
            <ul class="list-inside list-disc space-y-1">
                @foreach ($errors->all() as $error)
                    <li>{{ $error }}</li>
                @endforeach
            </ul>
        </div>
    @endif

    <form method="POST" action="{{ route('password.confirm.store') }}" class="space-y-5">
        @csrf

        <div>
            <label for="password" class="mp-label">{{ __('Contraseña') }}</label>
            <div class="relative">
                <input id="password" name="password" type="password" required autocomplete="current-password"
                       class="mp-input pr-14" autofocus>
                <button type="button" data-toggle-password="password" aria-pressed="false"
                        aria-label="{{ __('Mostrar contraseña') }}"
                        class="absolute right-1.5 top-1/2 flex h-11 w-11 -translate-y-1/2 items-center justify-center rounded-lg text-on-surface-variant hover:bg-surface-container">
                    <x-icon name="visibility" class="text-[22px]" />
                </button>
            </div>
        </div>

        <button type="submit" class="mp-btn mp-btn-primary w-full">
            {{ __('Confirmar y continuar') }}
            <x-icon name="arrow_forward" class="text-[21px]" />
        </button>

        <a href="{{ route('dashboard') }}" class="mp-btn mp-btn-quiet w-full">
            {{ __('Cancelar') }}
        </a>
    </form>
</x-auth-shell>
