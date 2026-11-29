const MAX_IMAGE_EDGE = 2400;
const PDF_TEXT_MIN_LENGTH = 40;

let ocrWorkerPromise = null;
let ocrLogger = null;

export function isPdfFile(file) {
    return file?.type === 'application/pdf' || /\.pdf$/i.test(file?.name || '');
}

export function isImageFile(file) {
    return Boolean(file?.type?.startsWith('image/')) || /\.(jpe?g|png|webp|gif|bmp|heic)$/i.test(file?.name || '');
}

export function drawImage(bitmap, maxEdge = MAX_IMAGE_EDGE) {
    const scale = Math.min(1, maxEdge / Math.max(bitmap.width, bitmap.height));
    const width = Math.max(1, Math.round(bitmap.width * scale));
    const height = Math.max(1, Math.round(bitmap.height * scale));
    const canvas = document.createElement('canvas');
    canvas.width = width;
    canvas.height = height;
    const context = canvas.getContext('2d');
    context.fillStyle = '#ffffff';
    context.fillRect(0, 0, width, height);
    context.drawImage(bitmap, 0, 0, width, height);
    return canvas;
}

async function getOcrWorker() {
    if (!ocrWorkerPromise) {
        ocrWorkerPromise = import('tesseract.js').then(async ({ createWorker }) => {
            return createWorker(['spa', 'eng'], 1, {
                workerPath: '/vendor/tesseract/worker.min.js',
                corePath: '/vendor/tesseract',
                langPath: '/vendor/tesseract/lang',
                gzip: false,
                logger: (message) => ocrLogger?.(message),
            });
        }).catch((error) => {
            ocrWorkerPromise = null;
            throw error;
        });
    }

    return ocrWorkerPromise;
}

function report(onProgress, percent, stage) {
    if (typeof onProgress === 'function') {
        onProgress(percent, stage);
    }
}

export async function recognizeCanvas(canvas, onProgress) {
    report(onProgress, 12, 'loading-ocr');
    ocrLogger = (message) => {
        const progress = Number(message?.progress) || 0;
        if (message?.status === 'loading language traineddata') {
            report(onProgress, 10 + progress * 10, 'loading-language');
        } else if (message?.status === 'loading tesseract core') {
            report(onProgress, 10 + progress * 5, 'loading-ocr');
        } else if (message?.status === 'initializing tesseract' || message?.status === 'initializing api') {
            report(onProgress, 20, 'initializing');
        } else if (message?.status === 'recognizing text') {
            report(onProgress, 22 + progress * 74, 'reading');
        }
    };

    try {
        const worker = await getOcrWorker();
        const { data } = await worker.recognize(canvas);
        report(onProgress, 100, 'done');
        return data?.text || '';
    } finally {
        ocrLogger = null;
    }
}

async function renderPdfPage(page, maxEdge = MAX_IMAGE_EDGE) {
    const viewport = page.getViewport({ scale: 2.2 });
    const width = Math.min(maxEdge, Math.round(viewport.width));
    const scale = width / viewport.width;
    const canvas = document.createElement('canvas');
    canvas.width = Math.max(1, width);
    canvas.height = Math.max(1, Math.round(viewport.height * scale));
    const context = canvas.getContext('2d');
    context.fillStyle = '#ffffff';
    context.fillRect(0, 0, canvas.width, canvas.height);
    await page.render({
        canvasContext: context,
        canvas,
        viewport: page.getViewport({ scale }),
    }).promise;

    return canvas;
}

export async function extractPdfText(file, options = {}) {
    const {
        pageNumber = 1,
        maxTextPages = 3,
        onProgress,
        onCanvas,
    } = options;

    report(onProgress, 3, 'preparing');

    const pdfjs = await import('pdfjs-dist');
    const workerModule = await import('pdfjs-dist/build/pdf.worker.min.mjs?url');
    pdfjs.GlobalWorkerOptions.workerSrc = workerModule.default;

    const loadingTask = pdfjs.getDocument({ data: await file.arrayBuffer() });
    const doc = await loadingTask.promise;

    try {
        const ocrPageNumber = Math.min(Math.max(Number(pageNumber) || 1, 1), doc.numPages);
        const pages = Math.min(doc.numPages, Math.max(1, Number(maxTextPages) || 3));
        let text = '';
        let firstCanvas = null;

        for (let currentPage = 1; currentPage <= pages; currentPage += 1) {
            const page = await doc.getPage(currentPage);
            const content = await page.getTextContent();
            const pageText = content.items
                .map((item) => `${item.str ?? ''}${item.hasEOL ? '\n' : ' '}`)
                .join('')
                .replace(/\s+\n/g, '\n')
                .trim();
            text += `${pageText}\n`;

            if (!firstCanvas && currentPage === ocrPageNumber) {
                firstCanvas = await renderPdfPage(page);
                if (typeof onCanvas === 'function') {
                    await onCanvas(firstCanvas);
                }
            }
        }

        if (!firstCanvas) {
            const page = await doc.getPage(ocrPageNumber);
            firstCanvas = await renderPdfPage(page);
            if (typeof onCanvas === 'function') {
                await onCanvas(firstCanvas);
            }
        }

        text = text.trim();
        if (text.length >= PDF_TEXT_MIN_LENGTH) {
            report(onProgress, 100, 'pdf-text');
            return { text, pageCount: doc.numPages, usedOcr: false };
        }

        const ocrText = await recognizeCanvas(firstCanvas, onProgress);
        return { text: ocrText, pageCount: doc.numPages, usedOcr: true };
    } finally {
        await loadingTask.destroy();
    }
}

export async function extractImageText(file, { onProgress } = {}) {
    report(onProgress, 2, 'preparing');
    const bitmap = await createImageBitmap(file);
    const canvas = drawImage(bitmap);
    bitmap.close?.();
    const text = await recognizeCanvas(canvas, onProgress);
    return { text, pageCount: 1, usedOcr: true };
}

export async function extractDocumentText(file, options = {}) {
    if (isPdfFile(file)) {
        return extractPdfText(file, options);
    }

    if (!isImageFile(file)) {
        throw new Error('unsupported-file');
    }

    return extractImageText(file, options);
}
