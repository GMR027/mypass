<!DOCTYPE html>
<html lang="{{ str_replace('_', '-', app()->getLocale()) }}">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>{{ __('Restablece tu segundo factor de My Pass') }}</title>
</head>
<body style="margin:0;padding:0;background:#f7f9ff;font-family:Arial,Helvetica,sans-serif;color:#121c26;">
    <div style="max-width:560px;margin:0 auto;padding:32px 20px;">
        <div style="background:#ffffff;border:1px solid #edf2ec;border-radius:20px;padding:32px;">
            <p style="margin:0 0 8px;font-size:13px;font-weight:700;letter-spacing:0.12em;text-transform:uppercase;color:#012d1d;">
                {{ __('Seguridad de tu cuenta') }}
            </p>
            <h1 style="margin:0 0 16px;font-size:26px;line-height:1.2;color:#121c26;">
                {{ __('Desactivar tu segundo factor') }}
            </h1>
            <p style="margin:0 0 12px;font-size:16px;line-height:1.6;color:#414844;">
                {{ __('Hola :name,', ['name' => $user->name]) }}
            </p>
            <p style="margin:0 0 20px;font-size:16px;line-height:1.6;color:#414844;">
                {{ __('Un administrador solicitó desactivar el segundo factor de tu cuenta My Pass. Si fuiste tú, confirma con el botón. El enlace vence en 30 minutos y solo se puede usar una vez.') }}
            </p>
            <p style="margin:0 0 24px;">
                <a href="{{ $resetUrl }}"
                   style="display:inline-block;background:#012d1d;color:#ffffff;text-decoration:none;font-size:16px;font-weight:700;padding:14px 22px;border-radius:12px;">
                    {{ __('Confirmar desactivación') }}
                </a>
            </p>
            <p style="margin:0 0 8px;font-size:13px;line-height:1.6;color:#717973;">
                {{ __('Si no puedes usar el botón, copia este enlace en tu navegador:') }}
            </p>
            <p style="margin:0 0 20px;font-size:12px;line-height:1.6;word-break:break-all;color:#414844;">
                {{ $resetUrl }}
            </p>
            <p style="margin:0;font-size:13px;line-height:1.6;color:#93000a;">
                {{ __('Si no pediste esto, ignora el mensaje y avisa al administrador. Tu segundo factor seguirá activo.') }}
            </p>
        </div>
        <p style="margin:16px 0 0;text-align:center;font-size:12px;color:#717973;">
            {{ __('My Pass no puede leer el contenido de tu bóveda.') }}
        </p>
    </div>
</body>
</html>
