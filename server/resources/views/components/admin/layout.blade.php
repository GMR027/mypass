@php
    $themePreference = in_array(request()->cookie('mypass_theme'), ['light', 'dark', 'system'], true)
        ? request()->cookie('mypass_theme')
        : 'system';
    $admin = auth()->user();
    $adminNav = [
        ['label' => __('Resumen'), 'href' => route('admin.dashboard'), 'icon' => 'dashboard', 'active' => request()->routeIs('admin.dashboard')],
        ['label' => __('Usuarios'), 'href' => route('admin.users.index'), 'icon' => 'group', 'active' => request()->routeIs('admin.users.*')],
        ['label' => __('Avisos'), 'href' => route('admin.announcements.index'), 'icon' => 'campaign', 'active' => request()->routeIs('admin.announcements.*')],
        ['label' => __('Auditoría'), 'href' => route('admin.audit.index'), 'icon' => 'receipt_long', 'active' => request()->routeIs('admin.audit.*')],
    ];
@endphp

<!DOCTYPE html>
<html lang="{{ str_replace('_', '-', app()->getLocale()) }}"
      data-theme="{{ $themePreference }}"
      @class(['dark' => $themePreference === 'dark'])>
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="{{ csrf_token() }}">
    <meta name="robots" content="noindex, nofollow">
    <title>{{ $title ?? __('Administración') }} · My Pass</title>
    <link rel="icon" type="image/png" sizes="32x32" href="{{ asset('images/favicon-32.png') }}">
    <link rel="apple-touch-icon" href="{{ asset('images/favicon-180.png') }}">
    <meta name="theme-color" content="{{ $themePreference === 'dark' ? '#08120e' : '#012d1d' }}">
    <x-translations />
    <script nonce="{{ $cspNonce }}">
        (function () {
            var preference = document.documentElement.getAttribute('data-theme') || 'system';
            var dark = preference === 'dark' || (preference === 'system' && window.matchMedia('(prefers-color-scheme: dark)').matches);
            document.documentElement.classList.toggle('dark', dark);
            var themeColor = document.querySelector('meta[name="theme-color"]');
            if (themeColor) {
                themeColor.setAttribute('content', dark ? '#08120e' : '#012d1d');
            }
        })();
    </script>
    @vite(['resources/css/app.css', 'resources/js/app.js'])
</head>
<body class="min-h-screen bg-surface text-on-surface">
    <a href="#admin-content" class="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-[70] focus:rounded-xl focus:bg-primary focus:px-4 focus:py-3 focus:text-on-primary">
        {{ __('Saltar al contenido') }}
    </a>

    <header class="sticky top-0 z-40 border-b border-outline-variant/40 bg-surface/90 backdrop-blur-xl">
        <div class="mp-container flex min-h-20 flex-wrap items-center justify-between gap-3 py-3">
            <div class="flex items-center gap-3">
                <x-brand :href="route('admin.dashboard')" />
                <span class="mp-badge mp-badge-neutral hidden sm:inline-flex">
                    <x-icon name="admin_panel_settings" class="text-[17px]" filled />
                    {{ __('Administración') }}
                </span>
            </div>

            <div class="flex items-center gap-1.5">
                <a href="{{ route('dashboard') }}" class="mp-btn mp-btn-quiet mp-btn-sm hidden sm:inline-flex">
                    <x-icon name="arrow_back" class="text-[18px]" />
                    {{ __('Volver a la app') }}
                </a>
                <x-theme-toggle compact />
                <form method="POST" action="{{ route('logout') }}">
                    @csrf
                    <button type="submit" class="mp-btn mp-btn-quiet mp-btn-sm">
                        <x-icon name="logout" class="text-[18px]" />
                        <span class="hidden sm:inline">{{ __('Salir') }}</span>
                    </button>
                </form>
            </div>
        </div>

        <div class="mp-container pb-3">
            <nav class="flex gap-1 overflow-x-auto" aria-label="{{ __('Navegación de administración') }}">
                @foreach ($adminNav as $item)
                    <a href="{{ $item['href'] }}"
                       @if ($item['active']) aria-current="page" @endif
                       class="mp-nav-link inline-flex min-h-11 shrink-0 items-center gap-2 rounded-xl px-3 text-[15px] font-semibold transition-all">
                        <x-icon :name="$item['icon']" class="text-[19px]" />
                        {{ $item['label'] }}
                    </a>
                @endforeach
            </nav>
        </div>
    </header>

    <main id="admin-content" class="mp-container py-7 lg:py-9">
        @if (session('status'))
            <div class="mp-alert mp-alert-success mb-5" role="status">
                <x-icon name="check_circle" class="mt-0.5 text-[21px]" filled />
                <p class="font-semibold">{{ session('status') }}</p>
            </div>
        @endif

        @if ($errors->any())
            <div class="mp-alert mp-alert-error mb-5" role="alert">
                <x-icon name="error" class="mt-0.5 text-[21px]" />
                <div>
                    <p class="font-semibold">{{ __('Revisa lo siguiente:') }}</p>
                    <ul class="mt-1 list-inside list-disc space-y-0.5">
                        @foreach ($errors->all() as $error)
                            <li>{{ $error }}</li>
                        @endforeach
                    </ul>
                </div>
            </div>
        @endif

        {{ $slot }}
    </main>

    <footer class="border-t border-outline-variant/40 py-6">
        <div class="mp-container flex flex-col items-center justify-between gap-2 text-sm text-on-surface-variant sm:flex-row">
            <p class="flex items-center gap-2 font-semibold text-on-surface">
                <span class="h-1.5 w-1.5 rounded-full bg-accent"></span>
                {{ __('Panel de administración') }}
            </p>
            <p>{{ __('Solo metadatos. El contenido de las bóvedas no es accesible.') }}</p>
        </div>
    </footer>
</body>
</html>
