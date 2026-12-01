<?php

use App\Http\Middleware\EnsureAccountIsActive;
use App\Http\Middleware\EnsureAdminHasTwoFactor;
use App\Http\Middleware\EnsureEmailTwoFactorVerified;
use App\Http\Middleware\EnsureUserIsAdmin;
use App\Http\Middleware\RequireRecentPassword;
use App\Http\Middleware\SecurityHeaders;
use App\Http\Middleware\SetApiLocale;
use App\Http\Middleware\SetLocale;
use App\Http\Middleware\TouchLastActive;
use Illuminate\Foundation\Application;
use Illuminate\Foundation\Configuration\Exceptions;
use Illuminate\Foundation\Configuration\Middleware;
use Illuminate\Http\Exceptions\ThrottleRequestsException;
use Illuminate\Http\Request;

return Application::configure(basePath: dirname(__DIR__))
    ->withRouting(
        web: __DIR__.'/../routes/web.php',
        api: __DIR__.'/../routes/api.php',
        commands: __DIR__.'/../routes/console.php',
        health: '/up',
    )
    ->withMiddleware(function (Middleware $middleware): void {
        // El TLS termina en ingress-nginx; sin esto Laravel genera URLs http://
        // y las cookies Secure no se comportan correctamente.
        $middleware->trustProxies(at: '*');
        $middleware->encryptCookies(except: ['mypass_easy', 'mypass_theme']);
        $middleware->validateCsrfTokens(except: ['share-target']);

        $middleware->alias([
            'email-2fa' => EnsureEmailTwoFactorVerified::class,
            'admin' => EnsureUserIsAdmin::class,
            'admin.2fa' => EnsureAdminHasTwoFactor::class,
            'active' => EnsureAccountIsActive::class,
            'touch-active' => TouchLastActive::class,
            'password.recent' => RequireRecentPassword::class,
        ]);

        $middleware->appendToGroup('web', [SetLocale::class, SecurityHeaders::class]);
        $middleware->appendToGroup('api', [SetApiLocale::class, SecurityHeaders::class]);
    })
    ->withExceptions(function (Exceptions $exceptions): void {
        $exceptions->shouldRenderJsonWhen(
            fn (Request $request) => $request->is('api/*') || $request->expectsJson(),
        );

        $exceptions->render(function (ThrottleRequestsException $exception, Request $request) {
            if (! $request->is('api/*') && ! $request->expectsJson()) {
                return null;
            }

            return response()->json([
                'message' => __('Demasiados intentos. Espera un momento y vuelve a intentar.'),
            ], 429, $exception->getHeaders());
        });
    })->create();
