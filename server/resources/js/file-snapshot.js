export async function snapshotFile(file) {
    if (!file) {
        throw new TypeError('A file is required');
    }

    const buffer = await file.arrayBuffer();
    return new File([new Uint8Array(buffer)], file.name || 'documento', {
        type: file.type || 'application/octet-stream',
        lastModified: Number(file.lastModified) || Date.now(),
    });
}

export function isMissingFileError(error) {
    if (!error) {
        return false;
    }

    if (error.name === 'NotFoundError') {
        return true;
    }

    return /requested file or directory could not be found/i.test(String(error.message || ''));
}

export function friendlyFileError(t, error, fallback = 'No se pudo leer el archivo seleccionado.') {
    if (isMissingFileError(error)) {
        return t('El archivo seleccionado ya no está disponible. Vuelve a elegirlo.');
    }

    return error?.message || t(fallback);
}
