<?php

namespace App\Http\Controllers;

use App\Services\TwoFactorResetService;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Validation\ValidationException;
use Illuminate\View\View;

class TwoFactorResetController extends Controller
{
    public function show(string $token, TwoFactorResetService $service): View
    {
        $reset = $service->find($token);

        return view('security.two-factor-reset', [
            'token' => $token,
            'reset' => $reset,
            'valid' => $reset?->isUsable() ?? false,
            'name' => $reset?->user?->name,
            'email' => $reset?->user?->email,
        ]);
    }

    public function confirm(string $token, Request $request, TwoFactorResetService $service): RedirectResponse
    {
        try {
            $service->consume($token);
        } catch (ValidationException $exception) {
            return redirect()
                ->route('two-factor-reset.show', ['token' => $token])
                ->withErrors($exception->errors());
        }

        $request->session()->invalidate();
        $request->session()->regenerateToken();

        return redirect()
            ->route('login')
            ->with('status', __('Tu segundo factor se desactivó. Entra con tu contraseña y vuelve a configurarlo.'));
    }
}
