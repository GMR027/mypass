<?php

namespace App\Support;

final class Format
{
    public static function bytes(?int $bytes): string
    {
        $bytes = max(0, (int) $bytes);

        if ($bytes < 1024) {
            return $bytes.' B';
        }

        $units = ['KB', 'MB', 'GB', 'TB'];
        $value = $bytes / 1024;
        $unit = 0;

        while ($value >= 1024 && $unit < count($units) - 1) {
            $value /= 1024;
            $unit++;
        }

        $decimals = $value >= 100 ? 0 : ($value >= 10 ? 1 : 2);

        return number_format($value, $decimals, '.', ',').' '.$units[$unit];
    }
}
