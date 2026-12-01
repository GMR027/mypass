<?php

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

class RequireRecentPassword
{
    /**
     * @param  Closure(Request): Response  $next
     */
    public function handle(Request $request, Closure $next): Response
    {
        $timeout = (int) config('auth.password_timeout', 10800);
        $confirmedAt = (int) $request->session()->get('auth.password_confirmed_at', 0);

        if ($confirmedAt >= time() - $timeout) {
            return $next($request);
        }

        if ($request->expectsJson()) {
            return response()->json([
                'message' => __('Confirma tu contraseña para continuar.'),
                'code' => 'password_confirmation_required',
            ], 423);
        }

        $candidate = $request->isMethod('GET')
            ? $request->fullUrl()
            : url()->previous(route('admin.dashboard'));
        $base = rtrim(url('/'), '/').'/';

        $request->session()->put(
            'url.intended',
            str_starts_with($candidate, $base) ? $candidate : route('admin.dashboard'),
        );

        return redirect()->route('password.confirm');
    }
}
