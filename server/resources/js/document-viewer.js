const t = (key) => (window.mypassT ? window.mypassT(key) : key);
const tf = (key, values) => (window.mypassTF ? window.mypassTF(key, values) : key);

const MIN_ZOOM = 1;
const MAX_ZOOM = 3;
const ZOOM_STEP = 0.25;
const MAX_CANVAS_WIDTH = 4096;
const MAX_CANVAS_HEIGHT = 8192;

let pdfjsPromise = null;

async function loadPdfJs() {
    if (!pdfjsPromise) {
        pdfjsPromise = import('pdfjs-dist')
            .then(async (pdfjs) => {
                const workerModule = await import('pdfjs-dist/build/pdf.worker.min.mjs?url');
                pdfjs.GlobalWorkerOptions.workerSrc = workerModule.default;
                return pdfjs;
            })
            .catch((error) => {
                pdfjsPromise = null;
                throw error;
            });
    }

    return pdfjsPromise;
}

export function isPdfDocument(mime, name) {
    return mime === 'application/pdf' || /\.pdf$/i.test(name || '');
}

export function isImageDocument(mime, name) {
    return Boolean(mime?.startsWith('image/')) || /\.(jpe?g|png|webp|gif|bmp|heic)$/i.test(name || '');
}

export class DocumentViewer {
    constructor() {
        this.dialog = document.getElementById('document-viewer-modal');
        this.title = document.getElementById('document-viewer-title');
        this.body = document.getElementById('document-viewer-body');
        this.status = document.getElementById('document-viewer-status');
        this.zoomControls = document.getElementById('document-viewer-zoom-controls');
        this.zoomValue = document.getElementById('document-viewer-zoom-value');
        this.zoomOut = document.getElementById('document-viewer-zoom-out');
        this.zoomIn = document.getElementById('document-viewer-zoom-in');
        this.zoomReset = document.getElementById('document-viewer-zoom-reset');
        this.pager = document.getElementById('document-viewer-pager');
        this.pageLabel = document.getElementById('document-viewer-page');
        this.previous = document.getElementById('document-viewer-previous');
        this.next = document.getElementById('document-viewer-next');
        this.downloadButton = document.getElementById('document-viewer-download');
        this.closeButton = document.getElementById('document-viewer-close');

        this.bytes = null;
        this.mime = '';
        this.fileName = '';
        this.mode = 'none';
        this.zoom = MIN_ZOOM;
        this.pageIndex = 0;
        this.pageCount = 0;
        this.pdfDocument = null;
        this.pdfLoadingTask = null;
        this.objectUrl = null;
        this.renderToken = 0;
        this.lastWidth = 0;
        this.resizeTimer = null;

        this.bind();
    }

    bind() {
        if (!this.dialog || !this.body) {
            return;
        }

        this.closeButton?.addEventListener('click', () => this.close());
        this.dialog.addEventListener('close', () => this.cleanup());
        this.downloadButton?.addEventListener('click', () => this.download());
        this.zoomOut?.addEventListener('click', () => this.setZoom(this.zoom - ZOOM_STEP));
        this.zoomIn?.addEventListener('click', () => this.setZoom(this.zoom + ZOOM_STEP));
        this.zoomReset?.addEventListener('click', () => this.setZoom(MIN_ZOOM));
        this.previous?.addEventListener('click', () => this.goToPage(-1));
        this.next?.addEventListener('click', () => this.goToPage(1));

        if ('ResizeObserver' in window) {
            this.resizeObserver = new ResizeObserver(() => this.scheduleLayoutRefresh());
            this.resizeObserver.observe(this.body);
        } else {
            window.addEventListener('resize', () => this.scheduleLayoutRefresh());
        }
    }

    scheduleLayoutRefresh() {
        if (!this.dialog?.open) {
            return;
        }

        const width = Math.round(this.body.clientWidth);
        if (width < 1 || Math.abs(width - this.lastWidth) < 8) {
            return;
        }

        window.clearTimeout(this.resizeTimer);
        this.resizeTimer = window.setTimeout(() => {
            if (!this.dialog?.open) {
                return;
            }
            if (this.mode === 'image') {
                this.layoutImage();
            } else if (this.mode === 'pdf' && this.pdfDocument) {
                this.renderPdfPage();
            }
        }, 180);
    }

    async open({ bytes, mime, name }) {
        if (!this.dialog || !this.body) {
            return;
        }

        this.cleanup();

        this.bytes = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
        this.mime = mime || '';
        this.fileName = name || t('Documento');
        this.zoom = MIN_ZOOM;
        this.pageIndex = 0;
        this.pageCount = 0;
        this.lastWidth = 0;

        if (this.title) {
            this.title.textContent = this.fileName;
        }

        this.updateZoom();
        this.updatePager();

        if (isPdfDocument(this.mime, this.fileName)) {
            this.setMode('pdf');
        } else if (isImageDocument(this.mime, this.fileName)) {
            this.setMode('image');
        } else {
            this.setMode('unsupported');
        }

        if (!this.dialog.open) {
            this.dialog.showModal();
        }
        this.lastWidth = Math.round(this.body.clientWidth);

        if (this.mode === 'pdf') {
            await this.openPdf();
        } else if (this.mode === 'image') {
            this.openImage();
        } else {
            this.showStatus(t('No se puede mostrar este archivo.'), true);
        }
    }

    setMode(mode) {
        this.mode = mode;
        if (this.zoomControls) {
            this.zoomControls.hidden = mode === 'unsupported';
        }
        if (this.pager) {
            this.pager.hidden = mode !== 'pdf';
        }
        this.body.replaceChildren();
        this.hideStatus();
    }

    openImage() {
        this.showStatus(t('Cargando documento…'));
        const type = this.mime || 'image/*';
        this.objectUrl = URL.createObjectURL(new Blob([this.bytes], { type }));

        const image = document.createElement('img');
        image.className = 'mp-document-viewer__image';
        image.alt = this.fileName;
        image.decoding = 'async';
        image.addEventListener('load', () => {
            if (this.mode !== 'image') {
                return;
            }
            this.layoutImage();
            this.hideStatus();
        });
        image.addEventListener('error', () => {
            if (this.mode !== 'image') {
                return;
            }
            this.showStatus(t('No se puede mostrar este archivo.'), true);
        });
        image.src = this.objectUrl;
        this.body.replaceChildren(image);
        this.body.scrollTop = 0;
        this.body.scrollLeft = 0;
    }

    layoutImage() {
        const image = this.body.querySelector('.mp-document-viewer__image');
        if (!image) {
            return;
        }

        const baseWidth = this.contentWidth();
        image.style.width = `${Math.round(baseWidth * this.zoom)}px`;
        image.style.maxWidth = 'none';
        image.style.height = 'auto';
        this.lastWidth = Math.round(this.body.clientWidth);
    }

    contentWidth() {
        const styles = window.getComputedStyle(this.body);
        const padding = (Number.parseFloat(styles.paddingLeft) || 0)
            + (Number.parseFloat(styles.paddingRight) || 0);
        return Math.max(180, this.body.clientWidth - padding - 2);
    }

    async openPdf() {
        this.showStatus(t('Cargando documento…'));

        try {
            const pdfjs = await loadPdfJs();
            if (this.mode !== 'pdf') {
                return;
            }

            const loadingTask = pdfjs.getDocument({ data: this.bytes.slice() });
            this.pdfLoadingTask = loadingTask;
            const document = await loadingTask.promise;
            if (this.mode !== 'pdf') {
                document.destroy?.()?.catch?.(() => {});
                return;
            }

            this.pdfDocument = document;
            this.pdfLoadingTask = null;
            this.pageCount = document.numPages;
            this.pageIndex = 0;
            this.updatePager();
            await this.renderPdfPage();
        } catch (error) {
            if (this.mode === 'pdf') {
                this.showStatus(t('No se puede mostrar este archivo.'), true);
            }
        }
    }

    async renderPdfPage() {
        if (!this.pdfDocument || this.mode !== 'pdf') {
            return;
        }

        const token = ++this.renderToken;
        this.showStatus(t('Cargando documento…'));

        try {
            const page = await this.pdfDocument.getPage(this.pageIndex + 1);
            if (token !== this.renderToken || this.mode !== 'pdf') {
                return;
            }

            const baseWidth = this.contentWidth();
            const cssWidth = Math.round(baseWidth * this.zoom);
            const baseViewport = page.getViewport({ scale: 1 });
            const deviceScale = Math.min(2.5, window.devicePixelRatio || 1);
            const renderWidth = Math.min(MAX_CANVAS_WIDTH, Math.round(cssWidth * deviceScale));
            const renderScale = Math.min(
                renderWidth / baseViewport.width,
                MAX_CANVAS_HEIGHT / baseViewport.height,
            );
            const viewport = page.getViewport({ scale: renderScale });

            const canvas = document.createElement('canvas');
            canvas.className = 'mp-document-viewer__canvas';
            canvas.width = Math.max(1, Math.floor(viewport.width));
            canvas.height = Math.max(1, Math.floor(viewport.height));
            canvas.style.width = `${cssWidth}px`;
            canvas.style.height = 'auto';
            canvas.setAttribute('role', 'img');
            canvas.setAttribute(
                'aria-label',
                tf('Página :current de :total', {
                    current: this.pageIndex + 1,
                    total: this.pageCount,
                }),
            );

            const context = canvas.getContext('2d', { alpha: false });
            context.fillStyle = '#ffffff';
            context.fillRect(0, 0, canvas.width, canvas.height);
            await page.render({ canvasContext: context, canvas, viewport }).promise;

            if (token !== this.renderToken || this.mode !== 'pdf') {
                return;
            }

            this.body.replaceChildren(canvas);
            this.body.scrollTop = 0;
            this.body.scrollLeft = 0;
            this.hideStatus();
            this.updatePager();
            this.lastWidth = Math.round(this.body.clientWidth);
        } catch (error) {
            if (token === this.renderToken && this.mode === 'pdf') {
                this.showStatus(t('No se puede mostrar este archivo.'), true);
            }
        }
    }

    setZoom(value) {
        const rounded = Math.round(value / ZOOM_STEP) * ZOOM_STEP;
        const next = Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, Math.round(rounded * 100) / 100));
        if (Math.abs(next - this.zoom) < 0.001) {
            return;
        }

        this.zoom = next;
        this.updateZoom();

        if (this.mode === 'image') {
            this.layoutImage();
        } else if (this.mode === 'pdf') {
            this.renderPdfPage();
        }
    }

    updateZoom() {
        if (this.zoomValue) {
            this.zoomValue.textContent = `${Math.round(this.zoom * 100)}%`;
        }
        if (this.zoomOut) {
            this.zoomOut.disabled = this.zoom <= MIN_ZOOM;
        }
        if (this.zoomIn) {
            this.zoomIn.disabled = this.zoom >= MAX_ZOOM;
        }
    }

    goToPage(delta) {
        if (!this.pdfDocument || this.mode !== 'pdf') {
            return;
        }

        const next = Math.min(this.pageCount - 1, Math.max(0, this.pageIndex + delta));
        if (next === this.pageIndex) {
            return;
        }

        this.pageIndex = next;
        this.updatePager();
        this.renderPdfPage();
    }

    updatePager() {
        if (this.pager) {
            this.pager.hidden = this.mode !== 'pdf' || this.pageCount <= 1;
        }
        if (this.pageLabel) {
            this.pageLabel.textContent = this.pageCount > 0
                ? tf('Página :current de :total', {
                    current: this.pageIndex + 1,
                    total: this.pageCount,
                })
                : '';
        }
        if (this.previous) {
            this.previous.disabled = this.pageIndex <= 0;
        }
        if (this.next) {
            this.next.disabled = this.pageCount <= 0 || this.pageIndex >= this.pageCount - 1;
        }
    }

    showStatus(message, isError = false) {
        if (!this.status) {
            return;
        }
        this.status.textContent = message;
        this.status.dataset.error = isError ? 'true' : 'false';
        this.status.hidden = false;
    }

    hideStatus() {
        if (this.status) {
            this.status.hidden = true;
            this.status.textContent = '';
        }
    }

    download() {
        if (!this.bytes) {
            return;
        }

        const type = this.mime || 'application/octet-stream';
        const url = URL.createObjectURL(new Blob([this.bytes], { type }));
        const anchor = document.createElement('a');
        anchor.href = url;
        anchor.download = this.downloadName();
        document.body.appendChild(anchor);
        anchor.click();
        anchor.remove();
        window.setTimeout(() => URL.revokeObjectURL(url), 60_000);
    }

    downloadName() {
        const fallback = this.fileName?.trim() || 'documento';
        if (/\.[a-z0-9]{2,5}$/i.test(fallback)) {
            return fallback;
        }

        const extension = {
            'application/pdf': 'pdf',
            'image/jpeg': 'jpg',
            'image/png': 'png',
            'image/webp': 'webp',
            'image/gif': 'gif',
            'image/bmp': 'bmp',
            'image/heic': 'heic',
        }[this.mime] || 'bin';

        return `${fallback}.${extension}`;
    }

    close() {
        this.dialog?.close();
    }

    cleanup() {
        this.renderToken += 1;

        if (this.resizeTimer) {
            window.clearTimeout(this.resizeTimer);
            this.resizeTimer = null;
        }

        this.pdfLoadingTask?.destroy?.()?.catch?.(() => {});
        this.pdfLoadingTask = null;
        this.pdfDocument?.destroy?.()?.catch?.(() => {});
        this.pdfDocument = null;

        if (this.objectUrl) {
            URL.revokeObjectURL(this.objectUrl);
            this.objectUrl = null;
        }

        this.body?.replaceChildren();
        this.hideStatus();
        this.bytes = null;
        this.mime = '';
        this.fileName = '';
        this.mode = 'none';
        this.zoom = MIN_ZOOM;
        this.pageIndex = 0;
        this.pageCount = 0;
        this.lastWidth = 0;

        if (this.title) {
            this.title.textContent = '';
        }
    }
}
