<x-layout :title="__('Restablecer segundo factor')">
    <div class="mx-auto max-w-xl">
        <div class="mp-card mp-card-pad">
            @if ($valid)
                @php
                    $maskedEmail = $email
                        ? mb_substr($email, 0, 2).'***'.mb_strstr($email, '@')
                        : null;
                @endphp

                <span class="mp-icon-tile-lg">
                    <x-icon name="vpn_key" class="text-[30px]" />
                </span>
                <h1 class="mp-title-lg mt-5">{{ __('Desactivar tu segundo factor') }}</h1>
                <p class="mp-body mt-3">
                    {{ __('Un administrador solicitó desactivar el segundo factor de tu cuenta. Si fuiste tú, confirma aquí abajo.') }}
                </p>

                @if ($maskedEmail)
                    <p class="mp-hint mt-3">{{ __('Cuenta: :email', ['email' => $maskedEmail]) }}</p>
                @endif

                @error('token')
                    <div class="mp-alert mp-alert-error mt-4" role="alert">
                        <x-icon name="error" class="mt-0.5 text-[21px]" />
                        <p>{{ $message }}</p>
                    </div>
                @enderror

                <form method="POST" action="{{ route('two-factor-reset.confirm', ['token' => $token]) }}" class="mt-5">
                    @csrf
                    <button type="submit" class="mp-btn mp-btn-danger w-full">
                        <x-icon name="lock_open" class="text-[21px]" />
                        {{ __('Sí, desactivar mi segundo factor') }}
                    </button>
                </form>

                <p class="mp-hint mt-4">
                    {{ __('Después tendrás que entrar con tu contraseña y volver a configurar la app de autenticación. Si no pediste esto, cierra esta página y avisa al administrador.') }}
                </p>
            @else
                <span class="mp-icon-tile-lg bg-error-container text-on-error-container">
                    <x-icon name="link_off" class="text-[30px]" />
                </span>
                <h1 class="mp-title-lg mt-5">{{ __('Enlace no válido') }}</h1>
                <p class="mp-body mt-3">
                    {{ __('Este enlace venció o ya fue usado. Pide al administrador que envíe uno nuevo.') }}
                </p>
                <a href="{{ route('login') }}" class="mp-btn mp-btn-primary mt-5">
                    <x-icon name="login" class="text-[21px]" />
                    {{ __('Volver a entrar') }}
                </a>
            @endif
        </div>
    </div>
</x-layout>
