import {
    formatDate,
    isExpired,
    newUuid,
    splitList,
} from './vault-secrets';
import { downloadMedicalCalendar, medicalCalendar } from './calendar';
import { centerCardInView, createCompactCard, createFlipCard, setDeckFlipped, syncDeckHeight } from './card-deck';
import { insuranceFromItem, isInsuranceItem } from './insurance';
import { extractDocumentText, isImageFile, isPdfFile } from './document-ocr.js';
import { parseMedicalText } from './medical-parser.js';
import { friendlyFileError, snapshotFile } from './file-snapshot';

const t = (key) => (window.mypassT ? window.mypassT(key) : key);
const tf = (key, values) => (window.mypassTF ? window.mypassTF(key, values) : key);
const locale = () => (window.mypassLocale === 'en' ? 'en-US' : 'es-MX');

function el(tag, className = '', text = null) {
    const node = document.createElement(tag);
    if (className) {
        node.className = className;
    }
    if (text !== null && text !== undefined) {
        node.textContent = text;
    }
    return node;
}

function icon(name, className = '') {
    return el('span', ['material-symbols-outlined', className].filter(Boolean).join(' '), name);
}

function button(label, className, iconName = null) {
    const node = el('button', className);
    node.type = 'button';
    if (iconName) {
        node.appendChild(icon(iconName, 'text-[18px]'));
    }
    node.appendChild(document.createTextNode(label));
    return node;
}

function safeObject(value) {
    return value && typeof value === 'object' && !Array.isArray(value) ? value : {};
}

function stringList(value) {
    return Array.isArray(value) ? value.filter(Boolean).map(String) : [];
}

export function isMedicalItem(item) {
    return item?.type === 'medical_card' || Boolean(item?.metadata?.medical);
}

export function medicalFromItem(item) {
    const raw = safeObject(item?.metadata?.medical);
    const insurance = safeObject(raw.insurance);
    const doctor = safeObject(raw.doctor);

    return {
        holder: typeof raw.holder === 'string' ? raw.holder : '',
        birthDate: typeof raw.birth_date === 'string' ? raw.birth_date : '',
        bloodType: typeof raw.blood_type === 'string' ? raw.blood_type : '',
        allergies: stringList(raw.allergies),
        conditions: stringList(raw.conditions),
        medications: stringList(raw.medications),
        medicationSchedule: Array.isArray(raw.medication_schedule)
            ? raw.medication_schedule.filter((entry) => entry && typeof entry === 'object').map((entry) => ({
                id: typeof entry.id === 'string' ? entry.id : newUuid(),
                name: typeof entry.name === 'string' ? entry.name : '',
                dose: typeof entry.dose === 'string' ? entry.dose : '',
                times: stringList(entry.times).map((time) => String(time).slice(0, 5)),
                startDate: typeof entry.start_date === 'string' ? entry.start_date : '',
                endDate: typeof entry.end_date === 'string' ? entry.end_date : '',
                notes: typeof entry.notes === 'string' ? entry.notes : '',
            }))
            : [],
        appointments: Array.isArray(raw.appointments)
            ? raw.appointments.filter((entry) => entry && typeof entry === 'object').map((entry) => ({
                id: typeof entry.id === 'string' ? entry.id : newUuid(),
                title: typeof entry.title === 'string' ? entry.title : '',
                date: typeof entry.date === 'string' ? entry.date : '',
                time: typeof entry.time === 'string' ? entry.time : '',
                location: typeof entry.location === 'string' ? entry.location : '',
                notes: typeof entry.notes === 'string' ? entry.notes : '',
                reminderMinutes: Number.isFinite(Number(entry.reminder_minutes))
                    ? Math.max(0, Number(entry.reminder_minutes))
                    : 1440,
            }))
            : [],
        emergencyContacts: Array.isArray(raw.emergency_contacts)
            ? raw.emergency_contacts.filter((contact) => contact && typeof contact === 'object').map((contact) => ({
                name: typeof contact.name === 'string' ? contact.name : '',
                relation: typeof contact.relation === 'string' ? contact.relation : '',
                phone: typeof contact.phone === 'string' ? contact.phone : '',
            }))
            : [],
        insurance: {
            provider: typeof insurance.provider === 'string' ? insurance.provider : '',
            plan: typeof insurance.plan === 'string' ? insurance.plan : '',
            policyNumber: typeof insurance.policy_number === 'string' ? insurance.policy_number : '',
            memberId: typeof insurance.member_id === 'string' ? insurance.member_id : '',
            phone: typeof insurance.phone === 'string' ? insurance.phone : '',
            linkedInsuranceId: typeof insurance.linked_item_id === 'string' ? insurance.linked_item_id : '',
        },
        doctor: {
            name: typeof doctor.name === 'string' ? doctor.name : '',
            phone: typeof doctor.phone === 'string' ? doctor.phone : '',
            clinic: typeof doctor.clinic === 'string' ? doctor.clinic : '',
        },
        organDonor: raw.organ_donor === true,
        notes: typeof raw.notes === 'string' ? raw.notes : '',
    };
}

export class MedicalApp {
    constructor(options) {
        this.options = options;
        this.items = [];
        this.search = '';
        this.editing = null;
        this.baseMetadata = {};
        this.existingBlobId = null;
        this.clearAttachment = false;
        this.fileLabel = '';
        this.wakeLock = null;
        this.presentingItem = null;
        this.selectedMedicalId = null;
        this.flippedMedicalId = null;
        this.ocrBusy = false;
        this.ocrText = '';
        this.ocrToken = 0;
        this.selectedFile = null;
        this.fileSnapshot = null;
        this.fileSnapshotToken = 0;
        this.bind();
    }

    bind() {
        this.panel = document.getElementById('panel-medical');
        if (!this.panel) {
            return;
        }

        this.list = document.getElementById('medical-list');
        this.empty = document.getElementById('medical-empty');
        this.emptyTitle = document.getElementById('medical-empty-title');
        this.emptyCopy = document.getElementById('medical-empty-copy');
        this.searchInput = document.getElementById('medical-search');
        this.addButton = document.getElementById('medical-add-open');
        this.modal = document.getElementById('medical-modal');
        this.form = document.getElementById('medical-form');
        this.modalTitle = document.getElementById('medical-modal-title');
        this.error = document.getElementById('medical-error');
        this.idInput = document.getElementById('medical-item-id');
        this.versionInput = document.getElementById('medical-item-version');
        this.blobInput = document.getElementById('medical-blob-id');
        this.titleInput = document.getElementById('medical-title');
        this.holderInput = document.getElementById('medical-holder');
        this.birthInput = document.getElementById('medical-birth');
        this.bloodInput = document.getElementById('medical-blood');
        this.organInput = document.getElementById('medical-organ-donor');
        this.allergiesInput = document.getElementById('medical-allergies');
        this.conditionsInput = document.getElementById('medical-conditions');
        this.medicationsList = document.getElementById('medical-medications-list');
        this.medicationAdd = document.getElementById('medical-medication-add');
        this.appointmentsList = document.getElementById('medical-appointments-list');
        this.appointmentAdd = document.getElementById('medical-appointment-add');
        this.contactName = document.getElementById('medical-contact-name');
        this.contactRelation = document.getElementById('medical-contact-relation');
        this.contactPhone = document.getElementById('medical-contact-phone');
        this.insuranceProvider = document.getElementById('medical-insurance-provider');
        this.insurancePlan = document.getElementById('medical-insurance-plan');
        this.insurancePolicy = document.getElementById('medical-insurance-policy');
        this.insuranceMember = document.getElementById('medical-insurance-member');
        this.insurancePhone = document.getElementById('medical-insurance-phone');
        this.insuranceLink = document.getElementById('medical-insurance-link');
        this.insuranceLinkStatus = document.getElementById('medical-insurance-link-status');
        this.insuranceGo = document.getElementById('medical-insurance-go');
        this.doctorName = document.getElementById('medical-doctor-name');
        this.doctorPhone = document.getElementById('medical-doctor-phone');
        this.doctorClinic = document.getElementById('medical-doctor-clinic');
        this.expiresInput = document.getElementById('medical-expires');
        this.fileInput = document.getElementById('medical-file');
        this.fileCurrent = document.getElementById('medical-file-current');
        this.fileName = document.getElementById('medical-file-name');
        this.fileClear = document.getElementById('medical-file-clear');
        this.ocrProgressWrap = document.getElementById('medical-ocr-progress-wrap');
        this.ocrProgressBar = document.getElementById('medical-ocr-progress');
        this.ocrPercent = document.getElementById('medical-ocr-percent');
        this.ocrStatus = document.getElementById('medical-ocr-status');
        this.ocrRetry = document.getElementById('medical-ocr-retry');
        this.ocrConfidence = document.getElementById('medical-ocr-confidence');
        this.notesInput = document.getElementById('medical-notes');
        this.saveButton = document.getElementById('medical-save');
        this.closeButton = document.getElementById('medical-close');
        this.cancelButton = document.getElementById('medical-cancel');
        this.presentation = document.getElementById('medical-presentation');
        this.presentationClose = document.getElementById('medical-presentation-close');

        this.addButton?.addEventListener('click', () => this.openNew());
        this.closeButton?.addEventListener('click', () => this.close());
        this.cancelButton?.addEventListener('click', () => this.close());
        this.modal?.addEventListener('close', () => this.resetForm());
        this.presentationClose?.addEventListener('click', () => this.closePresentation());
        this.presentation?.addEventListener('close', () => this.releasePresentation());

        this.searchInput?.addEventListener('input', () => {
            this.search = this.searchInput.value;
            this.render();
        });

        this.form?.addEventListener('submit', (event) => this.save(event));
        this.insuranceLink?.addEventListener('change', () => this.applyLinkedInsurance(this.insuranceLink.value));
        this.insuranceGo?.addEventListener('click', () => {
            this.close();
            this.options.switchTab?.('insurance');
        });
        this.medicationAdd?.addEventListener('click', () => this.addMedicationRow());
        this.appointmentAdd?.addEventListener('click', () => this.addAppointmentRow());
        this.medicationsList?.addEventListener('click', (event) => {
            const remove = event.target.closest('[data-med-remove]');
            if (remove) {
                remove.closest('[data-med-row]')?.remove();
            }
        });
        this.appointmentsList?.addEventListener('click', (event) => {
            const remove = event.target.closest('[data-appointment-remove]');
            if (remove) {
                remove.closest('[data-appointment-row]')?.remove();
            }
        });

        this.fileInput?.addEventListener('change', () => {
            if (this.fileInput.files?.length) {
                this.clearAttachment = false;
            }
            void this.selectFile(this.fileInput?.files?.[0] || null);
        });

        this.fileClear?.addEventListener('click', () => {
            this.clearAttachment = true;
            this.existingBlobId = null;
            this.fileLabel = '';
            this.ocrText = '';
            this.ocrToken += 1;
            this.clearSelectedFile();
            this.setOcrBusy(false);
            this.hideOcrProgress();
            if (this.ocrConfidence) {
                this.ocrConfidence.textContent = '';
            }
            this.renderFileState();
        });
        this.ocrRetry?.addEventListener('click', () => {
            const file = this.selectedFile || this.fileInput?.files?.[0];
            if (file) {
                this.extractCard(file);
            }
        });

        this.list?.addEventListener('click', (event) => this.handleListClick(event));
    }

    setItems(items) {
        this.items = (Array.isArray(items) ? items : []).filter(isMedicalItem);
        this.resolveLinkedInsurance();
        this.render();
    }

    insurancePolicies() {
        return (this.options.getItems?.() || [])
            .filter(isInsuranceItem)
            .filter((item) => item.state !== 'transferred')
            .filter((item) => ['health', 'major_medical'].includes(insuranceFromItem(item).category));
    }

    renderInsuranceLinkOptions(selectedId = '') {
        if (!this.insuranceLink) {
            return;
        }
        const policies = this.insurancePolicies();
        this.insuranceLink.replaceChildren();
        const none = document.createElement('option');
        none.value = '';
        none.textContent = t('Sin vincular');
        this.insuranceLink.appendChild(none);

        for (const item of policies) {
            const policy = insuranceFromItem(item);
            const option = document.createElement('option');
            option.value = item.id;
            option.textContent = [
                policy.provider || t('Aseguradora'),
                policy.product,
                policy.policyNumber ? `#${policy.policyNumber}` : '',
            ].filter(Boolean).join(' · ');
            option.selected = item.id === selectedId;
            this.insuranceLink.appendChild(option);
        }

        if (this.insuranceLinkStatus) {
            this.insuranceLinkStatus.textContent = policies.length > 0
                ? t('Elige una póliza para copiar sus datos. Si la póliza cambia, el carnet mostrará los datos actualizados.')
                : t('Todavía no tienes una póliza de salud o gastos médicos mayores en Seguros. Puedes capturar los datos manualmente o crear una póliza.');
        }
    }

    applyLinkedInsurance(policyId) {
        if (!policyId) {
            if (this.insuranceLinkStatus) {
                this.insuranceLinkStatus.textContent = t('Puedes capturar los datos manualmente si todavía no tienes una póliza en Seguros.');
            }
            return;
        }

        const item = this.insurancePolicies().find((candidate) => candidate.id === policyId);
        if (!item) {
            return;
        }
        const policy = insuranceFromItem(item);
        this.insuranceProvider.value = policy.provider;
        this.insurancePlan.value = policy.product;
        this.insurancePolicy.value = policy.policyNumber;
        this.insuranceMember.value = policy.memberId;
        this.insurancePhone.value = policy.emergencyPhone || policy.assistancePhone;
        if (this.insuranceLinkStatus) {
            this.insuranceLinkStatus.textContent = tf('Vinculado a :name. Los datos se actualizarán desde Seguros.', {
                name: [policy.provider, policy.product].filter(Boolean).join(' · ') || t('la póliza'),
            });
        }
    }

    resolveLinkedInsurance() {
        const policies = this.insurancePolicies();
        for (const item of this.items) {
            const insurance = item.metadata?.medical?.insurance;
            const linkedId = typeof insurance?.linked_item_id === 'string' ? insurance.linked_item_id : '';
            if (!linkedId) {
                continue;
            }
            const policyItem = policies.find((candidate) => candidate.id === linkedId);
            if (!policyItem) {
                continue;
            }
            const policy = insuranceFromItem(policyItem);
            insurance.provider = policy.provider || insurance.provider || '';
            insurance.plan = policy.product || insurance.plan || '';
            insurance.policy_number = policy.policyNumber || insurance.policy_number || '';
            insurance.member_id = policy.memberId || insurance.member_id || '';
            insurance.phone = policy.emergencyPhone || policy.assistancePhone || insurance.phone || '';
        }
    }

    reset() {
        this.items = [];
        this.search = '';
        this.selectedMedicalId = null;
        this.flippedMedicalId = null;
        this.closePresentation();
        this.close();
        this.render();
    }

    inputField(label, type, options = {}) {
        const wrapper = el('label', 'block');
        wrapper.appendChild(el('span', 'mp-hint block', label));
        const input = document.createElement('input');
        input.type = type;
        input.className = 'mp-input mt-1';
        input.autocomplete = 'off';
        if (options.placeholder) {
            input.placeholder = options.placeholder;
        }
        if (options.maxlength) {
            input.maxLength = options.maxlength;
        }
        if (options.value) {
            input.value = options.value;
        }
        wrapper.appendChild(input);
        return { wrapper, input };
    }

    addMedicationRow(medication = {}) {
        if (!this.medicationsList) {
            return;
        }

        const row = el('div', 'rounded-xl border border-outline-variant/60 bg-surface-container-low p-3');
        row.dataset.medRow = '';
        row.dataset.medId = medication.id || newUuid();

        const grid = el('div', 'grid gap-2 sm:grid-cols-2');
        const name = this.inputField(t('Medicamento'), 'text', {
            placeholder: t('Losartán'),
            maxlength: 120,
            value: medication.name || '',
        });
        const dose = this.inputField(t('Dosis'), 'text', {
            placeholder: t('50 mg'),
            maxlength: 80,
            value: medication.dose || '',
        });
        const times = this.inputField(t('Horas (separadas por comas)'), 'text', {
            placeholder: '08:00, 20:00',
            maxlength: 120,
            value: (medication.times || []).join(', '),
        });
        name.input.dataset.medName = '';
        dose.input.dataset.medDose = '';
        times.input.dataset.medTimes = '';
        grid.append(name.wrapper, dose.wrapper, times.wrapper);

        const dates = el('div', 'mt-2 grid gap-2 sm:grid-cols-2');
        const start = this.inputField(t('Desde (opcional)'), 'date', { value: medication.startDate || '' });
        const end = this.inputField(t('Hasta (opcional)'), 'date', { value: medication.endDate || '' });
        start.input.dataset.medStart = '';
        end.input.dataset.medEnd = '';
        dates.append(start.wrapper, end.wrapper);

        const footer = el('div', 'mt-2 flex justify-end');
        const remove = el('button', 'mp-btn mp-btn-danger mp-btn-sm', t('Quitar'));
        remove.type = 'button';
        remove.dataset.medRemove = '';
        footer.appendChild(remove);

        row.append(grid, dates, footer);
        this.medicationsList.appendChild(row);

        if (!medication.name) {
            name.input.focus();
        }
    }

    addAppointmentRow(appointment = {}) {
        if (!this.appointmentsList) {
            return;
        }

        const row = el('div', 'rounded-xl border border-outline-variant/60 bg-surface-container-low p-3');
        row.dataset.appointmentRow = '';
        row.dataset.appointmentId = appointment.id || newUuid();

        const grid = el('div', 'grid gap-2 sm:grid-cols-2');
        const title = this.inputField(t('Motivo o especialidad'), 'text', {
            placeholder: t('Cardiólogo'),
            maxlength: 120,
            value: appointment.title || '',
        });
        const location = this.inputField(t('Lugar (opcional)'), 'text', {
            placeholder: t('Consultorio, clínica…'),
            maxlength: 180,
            value: appointment.location || '',
        });
        title.input.dataset.appointmentTitle = '';
        location.input.dataset.appointmentLocation = '';
        grid.append(title.wrapper, location.wrapper);

        const when = el('div', 'mt-2 grid gap-2 sm:grid-cols-2');
        const date = this.inputField(t('Fecha'), 'date', { value: appointment.date || '' });
        const time = this.inputField(t('Hora'), 'time', { value: appointment.time || '' });
        date.input.dataset.appointmentDate = '';
        time.input.dataset.appointmentTime = '';
        when.append(date.wrapper, time.wrapper);

        const options = el('div', 'mt-2 grid gap-2 sm:grid-cols-2');
        const notes = this.inputField(t('Notas (opcional)'), 'text', {
            placeholder: t('Llevar estudios…'),
            maxlength: 240,
            value: appointment.notes || '',
        });
        notes.input.dataset.appointmentNotes = '';
        const reminderWrap = el('label', 'block');
        reminderWrap.appendChild(el('span', 'mp-hint block', t('Avisarme')));
        const reminder = document.createElement('select');
        reminder.className = 'mp-select mt-1';
        reminder.dataset.appointmentReminder = '';
        for (const [value, label] of [
            ['1440', t('1 día antes')],
            ['120', t('2 horas antes')],
            ['30', t('30 minutos antes')],
        ]) {
            const option = document.createElement('option');
            option.value = value;
            option.textContent = label;
            option.selected = Number(appointment.reminderMinutes || 1440) === Number(value);
            reminder.appendChild(option);
        }
        reminderWrap.appendChild(reminder);
        options.append(notes.wrapper, reminderWrap);

        const footer = el('div', 'mt-2 flex justify-end');
        const remove = el('button', 'mp-btn mp-btn-danger mp-btn-sm', t('Quitar'));
        remove.type = 'button';
        remove.dataset.appointmentRemove = '';
        footer.appendChild(remove);

        row.append(grid, when, options, footer);
        this.appointmentsList.appendChild(row);

        if (!appointment.title) {
            title.input.focus();
        }
    }

    readMedications() {
        return Array.from(this.medicationsList?.querySelectorAll('[data-med-row]') || [])
            .map((row) => {
                const name = row.querySelector('[data-med-name]')?.value.trim() || '';
                const times = (row.querySelector('[data-med-times]')?.value || '')
                    .split(/[,\s;]+/)
                    .map((value) => value.trim().slice(0, 5))
                    .filter((value) => /^\d{1,2}:\d{2}$/.test(value))
                    .map((value) => value.padStart(5, '0'));
                return {
                    id: row.dataset.medId || newUuid(),
                    name,
                    dose: row.querySelector('[data-med-dose]')?.value.trim() || '',
                    times: [...new Set(times)],
                    start_date: row.querySelector('[data-med-start]')?.value || '',
                    end_date: row.querySelector('[data-med-end]')?.value || '',
                };
            })
            .filter((entry) => entry.name);
    }

    readAppointments() {
        return Array.from(this.appointmentsList?.querySelectorAll('[data-appointment-row]') || [])
            .map((row) => ({
                id: row.dataset.appointmentId || newUuid(),
                title: row.querySelector('[data-appointment-title]')?.value.trim() || '',
                date: row.querySelector('[data-appointment-date]')?.value || '',
                time: row.querySelector('[data-appointment-time]')?.value.slice(0, 5) || '',
                location: row.querySelector('[data-appointment-location]')?.value.trim() || '',
                notes: row.querySelector('[data-appointment-notes]')?.value.trim() || '',
                reminder_minutes: Number(row.querySelector('[data-appointment-reminder]')?.value || 1440),
            }))
            .filter((entry) => entry.title);
    }

    renderMedicationRows(schedule, legacy) {
        if (!this.medicationsList) {
            return;
        }
        this.medicationsList.replaceChildren();
        const rows = Array.isArray(schedule) && schedule.length > 0
            ? schedule
            : (legacy || []).map((name) => ({ name }));
        for (const medication of rows) {
            this.addMedicationRow(medication);
        }
        if (rows.length === 0) {
            this.addMedicationRow();
        }
    }

    renderAppointmentRows(appointments) {
        if (!this.appointmentsList) {
            return;
        }
        this.appointmentsList.replaceChildren();
        for (const appointment of appointments || []) {
            this.addAppointmentRow(appointment);
        }
    }

    openNew() {
        if (!this.modal) {
            return;
        }

        this.editing = null;
        this.baseMetadata = {};
        this.existingBlobId = null;
        this.clearAttachment = false;
        this.fileLabel = '';
        this.ocrText = '';
        this.ocrToken += 1;
        this.clearSelectedFile();
        this.setOcrBusy(false);
        this.hideOcrProgress();
        if (this.ocrConfidence) {
            this.ocrConfidence.textContent = '';
        }
        this.modalTitle.textContent = t('Nuevo carnet médico');
        this.form.reset();
        this.idInput.value = '';
        this.versionInput.value = '';
        this.blobInput.value = '';
        this.renderMedicationRows([], []);
        this.renderAppointmentRows([]);
        this.renderInsuranceLinkOptions('');
        this.renderFileState();
        this.hideError();
        this.modal.showModal();
        this.titleInput?.focus();
    }

    openEdit(item) {
        if (!this.modal) {
            return;
        }

        const medical = medicalFromItem(item);
        const contact = medical.emergencyContacts[0] || { name: '', relation: '', phone: '' };
        this.editing = item;
        window.dispatchEvent(new CustomEvent('mypass:item-open', { detail: { id: item.id } }));
        this.baseMetadata = item.metadata ? { ...item.metadata } : {};
        this.existingBlobId = item.blob_id || null;
        this.clearAttachment = false;
        this.fileLabel = item.blob_id ? (item.metadata?.original_name || '') : '';
        this.ocrText = item.metadata?.ocr_text || '';
        this.ocrToken += 1;
        this.clearSelectedFile();
        this.setOcrBusy(false);
        this.hideOcrProgress();
        if (this.ocrConfidence) {
            this.ocrConfidence.textContent = '';
        }
        this.modalTitle.textContent = t('Editar carnet médico');
        this.form.reset();
        this.idInput.value = item.id;
        this.versionInput.value = String(item.version || '');
        this.blobInput.value = item.blob_id || '';
        this.titleInput.value = item.metadata?.title || '';
        this.holderInput.value = medical.holder;
        this.birthInput.value = medical.birthDate;
        this.bloodInput.value = medical.bloodType;
        this.organInput.checked = medical.organDonor;
        this.allergiesInput.value = medical.allergies.join(', ');
        this.conditionsInput.value = medical.conditions.join(', ');
        this.renderMedicationRows(medical.medicationSchedule, medical.medications);
        this.renderAppointmentRows(medical.appointments);
        this.contactName.value = contact.name;
        this.contactRelation.value = contact.relation;
        this.contactPhone.value = contact.phone;
        this.insuranceProvider.value = medical.insurance.provider;
        this.insurancePlan.value = medical.insurance.plan;
        this.insurancePolicy.value = medical.insurance.policyNumber;
        this.insuranceMember.value = medical.insurance.memberId;
        this.insurancePhone.value = medical.insurance.phone;
        this.renderInsuranceLinkOptions(medical.insurance.linkedInsuranceId);
        this.applyLinkedInsurance(medical.insurance.linkedInsuranceId);
        this.doctorName.value = medical.doctor.name;
        this.doctorPhone.value = medical.doctor.phone;
        this.doctorClinic.value = medical.doctor.clinic;
        this.expiresInput.value = item.expires_at ? String(item.expires_at).slice(0, 10) : '';
        this.notesInput.value = medical.notes;
        this.renderFileState();
        this.hideError();
        this.modal.showModal();
        this.titleInput?.focus();
    }

    close() {
        if (this.modal?.open) {
            this.modal.close();
        }
    }

    resetForm() {
        this.editing = null;
        this.baseMetadata = {};
        this.existingBlobId = null;
        this.clearAttachment = false;
        this.fileLabel = '';
        this.ocrText = '';
        this.ocrToken += 1;
        this.clearSelectedFile();
        this.form?.reset();
        this.medicationsList?.replaceChildren();
        this.appointmentsList?.replaceChildren();
        this.setOcrBusy(false);
        this.hideOcrProgress();
        if (this.ocrConfidence) {
            this.ocrConfidence.textContent = '';
        }
        this.hideError();
        this.renderFileState();
    }

    clearSelectedFile() {
        this.fileSnapshotToken += 1;
        this.selectedFile = null;
        this.fileSnapshot = null;
        if (this.fileInput) {
            this.fileInput.value = '';
        }
    }

    hasSelectedFile() {
        return Boolean(this.selectedFile || this.fileInput?.files?.length);
    }

    async selectFile(file) {
        const token = ++this.fileSnapshotToken;
        this.selectedFile = null;
        this.ocrText = '';
        this.ocrToken += 1;
        this.setOcrBusy(false);
        this.hideOcrProgress();

        if (!file) {
            this.fileSnapshot = null;
            this.renderFileState();
            return;
        }

        if (!isPdfFile(file) && !isImageFile(file)) {
            this.showError(t('Usa un PDF, JPG, PNG o WEBP.'));
            this.clearSelectedFile();
            this.renderFileState();
            return;
        }

        if (file.size > 25 * 1024 * 1024) {
            this.showError(t('El archivo supera los 25 MB.'));
            this.clearSelectedFile();
            this.renderFileState();
            return;
        }

        this.renderFileState();

        const snapshot = (async () => {
            try {
                const cached = await snapshotFile(file);
                if (token !== this.fileSnapshotToken) {
                    return null;
                }
                this.selectedFile = cached;
                return cached;
            } catch (error) {
                if (token === this.fileSnapshotToken) {
                    this.selectedFile = null;
                    if (this.fileInput) {
                        this.fileInput.value = '';
                    }
                    this.showError(friendlyFileError(t, error));
                    this.renderFileState();
                }
                return null;
            }
        })();

        this.fileSnapshot = snapshot;
        const cached = await snapshot;
        if (token !== this.fileSnapshotToken) {
            return;
        }
        if (this.fileSnapshot === snapshot) {
            this.fileSnapshot = null;
        }
        this.renderFileState();

        if (cached) {
            await this.extractCard(cached);
        }
    }

    renderFileState() {
        if (!this.fileCurrent) {
            return;
        }

        const file = this.selectedFile || this.fileInput?.files?.[0];
        const label = file?.name || (!this.clearAttachment ? this.fileLabel : '');
        this.fileCurrent.hidden = !label;
        if (this.fileName) {
            this.fileName.textContent = label;
        }
        if (this.ocrRetry) {
            this.ocrRetry.disabled = this.ocrBusy || !this.hasSelectedFile();
        }
    }

    async extractCard(file) {
        if (!file || this.ocrBusy) {
            return;
        }
        if (!isPdfFile(file) && !isImageFile(file)) {
            this.showError(t('Usa un PDF, JPG, PNG o WEBP.'));
            return;
        }
        if (file.size > 25 * 1024 * 1024) {
            this.showError(t('El archivo supera los 25 MB.'));
            return;
        }

        this.hideError();
        const token = ++this.ocrToken;
        this.setOcrBusy(true);
        this.setOcrProgress(2, t('Preparando archivo…'));
        if (this.ocrConfidence) {
            this.ocrConfidence.textContent = '';
        }

        try {
            const { text } = await extractDocumentText(file, {
                onProgress: (percent, stage) => this.reportOcrStage(percent, stage),
            });
            if (token !== this.ocrToken || !this.modal?.open) {
                return;
            }
            this.ocrText = String(text || '').slice(0, 20000);
            const parsed = parseMedicalText(text || '');
            this.applyParsedCard(parsed);
            this.setOcrConfidence(parsed.confidence);
            this.options.toast?.(t('Datos detectados. Revísalos antes de guardar.'));
        } catch (error) {
            if (token === this.ocrToken) {
                this.showError(
                    error?.message === 'unsupported-file'
                        ? t('Usa un PDF, JPG, PNG o WEBP.')
                        : friendlyFileError(t, error, 'No se pudo leer el archivo. Puedes escribir los datos a mano.'),
                );
            }
        } finally {
            if (token === this.ocrToken) {
                this.setOcrBusy(false);
                this.hideOcrProgress();
            }
        }
    }

    reportOcrStage(percent, stage) {
        const messages = {
            preparing: t('Preparando archivo…'),
            'loading-ocr': t('Cargando OCR…'),
            'loading-language': t('Cargando idioma…'),
            initializing: t('Iniciando OCR…'),
            reading: t('Leyendo texto…'),
            done: t('Lectura completada.'),
            'pdf-text': t('Texto extraído del PDF.'),
        };
        this.setOcrProgress(percent, messages[stage] || t('Leyendo texto…'));
    }

    setOcrBusy(busy) {
        this.ocrBusy = busy;
        if (this.saveButton) {
            this.saveButton.disabled = busy;
        }
        if (this.ocrRetry) {
            this.ocrRetry.disabled = busy || !this.hasSelectedFile();
        }
        this.form?.setAttribute('aria-busy', busy ? 'true' : 'false');
    }

    setOcrProgress(percent, message) {
        if (this.ocrProgressWrap) {
            this.ocrProgressWrap.hidden = false;
        }
        if (this.ocrProgressBar) {
            this.ocrProgressBar.style.width = `${Math.max(0, Math.min(100, percent))}%`;
        }
        if (this.ocrPercent) {
            this.ocrPercent.textContent = `${Math.round(percent)}%`;
        }
        if (this.ocrStatus && message) {
            this.ocrStatus.textContent = message;
        }
    }

    hideOcrProgress() {
        if (this.ocrProgressWrap) {
            this.ocrProgressWrap.hidden = true;
        }
        if (this.ocrProgressBar) {
            this.ocrProgressBar.style.width = '0%';
        }
        if (this.ocrPercent) {
            this.ocrPercent.textContent = '0%';
        }
    }

    setOcrConfidence(confidence) {
        if (!this.ocrConfidence) {
            return;
        }
        this.ocrConfidence.textContent = confidence > 0
            ? tf('Confianza de lectura: :percent%', { percent: Math.round(confidence * 100) })
            : '';
    }

    fillInput(input, value) {
        if (!input || !value) {
            return;
        }
        if (!String(input.value || '').trim()) {
            input.value = value;
        }
    }

    applyParsedCard(parsed) {
        if (!parsed) {
            return;
        }

        this.fillInput(this.holderInput, parsed.holder);
        this.fillInput(this.birthInput, parsed.birthDate);
        if (parsed.bloodType && !this.bloodInput.value) {
            this.bloodInput.value = parsed.bloodType;
        }
        if (parsed.allergies.length > 0 && !this.allergiesInput.value.trim()) {
            this.allergiesInput.value = parsed.allergies.join(', ');
        }
        if (parsed.conditions.length > 0 && !this.conditionsInput.value.trim()) {
            this.conditionsInput.value = parsed.conditions.join(', ');
        }
        this.fillInput(this.insuranceProvider, parsed.insuranceProvider);
        this.fillInput(this.insurancePlan, parsed.insurancePlan);
        this.fillInput(this.insurancePolicy, parsed.insurancePolicy);
        this.fillInput(this.insuranceMember, parsed.insuranceMember);
        this.fillInput(this.insurancePhone, parsed.insurancePhone);
        this.fillInput(this.doctorName, parsed.doctorName);
        this.fillInput(this.doctorPhone, parsed.doctorPhone);
        this.fillInput(this.doctorClinic, parsed.doctorClinic);
        this.fillInput(this.expiresInput, parsed.expiresAt);
        this.fillInput(this.notesInput, parsed.notes);

        if (!this.titleInput.value.trim()) {
            const detail = parsed.insuranceProvider || parsed.holder;
            this.titleInput.value = [t('Carnet médico'), detail].filter(Boolean).join(' — ');
        }
    }

    showError(message) {
        if (!this.error) {
            return;
        }
        this.error.textContent = message;
        this.error.hidden = false;
    }

    hideError() {
        if (this.error) {
            this.error.hidden = true;
        }
    }

    async save(event) {
        event.preventDefault();
        const pendingSnapshot = this.fileSnapshot;
        if (pendingSnapshot) {
            const cached = await pendingSnapshot;
            if (!cached) {
                return;
            }
        }
        if (this.ocrBusy) {
            return;
        }
        this.hideError();

        const title = this.titleInput.value.trim();
        if (!title) {
            this.showError(t('Escribe un nombre para el carnet.'));
            this.titleInput.focus();
            return;
        }

        const file = this.selectedFile;
        if (file && file.size > 25 * 1024 * 1024) {
            this.showError(t('El archivo supera los 25 MB.'));
            return;
        }

        const previous = this.editing ? medicalFromItem(this.editing) : null;
        const medicationSchedule = this.readMedications();
        const appointments = this.readAppointments();
        const contacts = previous?.emergencyContacts ? [...previous.emergencyContacts] : [];
        const primaryContact = {
            name: this.contactName.value.trim(),
            relation: this.contactRelation.value.trim(),
            phone: this.contactPhone.value.trim(),
        };
        if (primaryContact.name || primaryContact.phone) {
            contacts[0] = primaryContact;
        } else {
            contacts.shift();
        }

        const metadata = {
            ...this.baseMetadata,
            title,
            type: 'medical_card',
            expires_at: this.expiresInput.value || null,
            medical: {
                ...(this.baseMetadata.medical || {}),
                holder: this.holderInput.value.trim(),
                birth_date: this.birthInput.value || '',
                blood_type: this.bloodInput.value,
                allergies: splitList(this.allergiesInput.value),
                conditions: splitList(this.conditionsInput.value),
                medications: medicationSchedule.map((entry) => entry.name),
                medication_schedule: medicationSchedule,
                appointments,
                emergency_contacts: contacts,
                insurance: {
                    provider: this.insuranceProvider.value.trim(),
                    plan: this.insurancePlan.value.trim(),
                    policy_number: this.insurancePolicy.value.trim(),
                    member_id: this.insuranceMember.value.trim(),
                    phone: this.insurancePhone.value.trim(),
                    linked_item_id: this.insuranceLink?.value || '',
                },
                doctor: {
                    name: this.doctorName.value.trim(),
                    phone: this.doctorPhone.value.trim(),
                    clinic: this.doctorClinic.value.trim(),
                },
                organ_donor: this.organInput.checked,
                notes: this.notesInput.value.trim(),
            },
        };

        if (this.ocrText) {
            metadata.ocr_text = this.ocrText.slice(0, 20000);
        } else if (file || this.clearAttachment) {
            delete metadata.ocr_text;
        }

        if (file) {
            metadata.original_name = file.name;
            metadata.mime = file.type || 'application/octet-stream';
            metadata.size = file.size;
        } else if (this.clearAttachment) {
            delete metadata.original_name;
            delete metadata.mime;
            delete metadata.size;
        }

        this.saveButton.disabled = true;
        const original = this.saveButton.textContent;
        this.saveButton.textContent = t('Guardando…');

        try {
            await this.options.saveItem({
                itemId: this.editing?.id || null,
                newId: this.editing ? null : newUuid(),
                version: this.editing?.version || null,
                type: 'medical_card',
                metadata,
                file,
                blobId: file ? this.existingBlobId : (this.clearAttachment ? null : this.existingBlobId),
            });
            this.close();
            this.options.toast?.(t('Carnet médico guardado.'));
        } catch (error) {
            this.showError(friendlyFileError(t, error, 'No se pudo guardar el carnet médico.'));
        } finally {
            this.saveButton.disabled = false;
            this.saveButton.textContent = original;
        }
    }

    handleListClick(event) {
        const targetCard = event.target.closest('[data-medical-id]');
        const action = event.target.closest('[data-medical-action]');
        if (!action) {
            if (targetCard?.classList.contains('mp-deck-card--compact')) {
                const targetItem = this.items.find((candidate) => candidate.id === targetCard.dataset.medicalId);
                if (targetItem) {
                    this.selectedMedicalId = targetItem.id;
                    this.flippedMedicalId = null;
                    this.render();
                    window.requestAnimationFrame(() => {
                        centerCardInView(this.list?.querySelector(`[data-medical-id="${CSS.escape(targetItem.id)}"]`));
                    });
                }
            }
            return;
        }

        const card = action.closest('[data-medical-id]');
        const item = this.items.find((candidate) => candidate.id === card?.dataset.medicalId);
        if (!item) {
            return;
        }

        const actionName = action.dataset.medicalAction;
        if (actionName === 'present') {
            this.present(item);
        } else if (actionName === 'edit') {
            this.openEdit(item);
        } else if (actionName === 'calendar') {
            if (!downloadMedicalCalendar(item, medicalFromItem(item))) {
                this.options.toast?.(t('Agrega una hora o una cita para crear recordatorios.'));
            }
        } else if (actionName === 'share') {
            this.options.openShare?.(item);
        } else if (actionName === 'open') {
            this.options.openItem?.(item);
        } else if (actionName === 'download') {
            this.options.downloadItem?.(item, action);
        } else if (actionName === 'delete') {
            this.options.deleteItem?.(item, action);
        }
    }

    render() {
        if (!this.list) {
            return;
        }

        const query = this.search.trim().toLowerCase();
        const filtered = this.items
            .filter((item) => item.state !== 'transferred')
            .filter((item) => {
                if (!query) {
                    return true;
                }
                const medical = medicalFromItem(item);
                return [
                    item.metadata?.title,
                    medical.holder,
                    medical.insurance.provider,
                    medical.insurance.policyNumber,
                    medical.doctor.name,
                    ...medical.allergies,
                    ...medical.conditions,
                    ...medical.medications,
                    ...medical.medicationSchedule.map((entry) => `${entry.name} ${entry.dose}`),
                    ...medical.appointments.map((entry) => `${entry.title} ${entry.location}`),
                ].filter(Boolean).some((value) => String(value).toLowerCase().includes(query));
            })
            .sort((a, b) => String(a.metadata?.title || '').localeCompare(String(b.metadata?.title || ''), locale()));

        this.empty.hidden = filtered.length > 0;
        if (this.items.length === 0) {
            this.emptyTitle.textContent = t('Aún no tienes un carnet médico.');
            this.emptyCopy.textContent = t('Agrega tus datos de emergencia y tu seguro para tenerlos a mano.');
        } else if (filtered.length === 0) {
            this.emptyTitle.textContent = t('No hay carnets que coincidan.');
            this.emptyCopy.textContent = t('Prueba con otra búsqueda.');
        }

        if (this.selectedMedicalId && !filtered.some((item) => item.id === this.selectedMedicalId)) {
            this.selectedMedicalId = null;
            this.flippedMedicalId = null;
        }
        if (this.flippedMedicalId && this.flippedMedicalId !== this.selectedMedicalId) {
            this.flippedMedicalId = null;
        }

        this.list.replaceChildren();
        const deck = el('div', 'mp-deck');
        filtered.forEach((item, index) => {
            const selected = item.id === this.selectedMedicalId;
            const card = selected ? this.renderFlipCard(item) : this.renderCompactCard(item);
            card.style.setProperty('--deck-index', String(index));
            deck.appendChild(card);
            if (selected) {
                window.requestAnimationFrame(() => syncDeckHeight(card));
            }
        });
        this.list.appendChild(deck);
    }

    renderCompactCard(item) {
        const medical = medicalFromItem(item);
        const content = el('div', 'flex flex-col');
        content.appendChild(this.medicalHeader(item, medical));
        content.appendChild(el(
            'p',
            'mt-3 text-[13px] text-on-surface-variant',
            `${t('Grupo sanguíneo')}: ${medical.bloodType || '—'} · ${t('Donante')}: ${medical.organDonor ? t('Sí') : t('No')}`,
        ));

        const card = createCompactCard({
            className: 'mp-medical-card',
            dataset: { medicalId: item.id },
            content,
        });
        return card;
    }

    renderFlipCard(item) {
        const medical = medicalFromItem(item);
        const front = el('div', 'flex h-full flex-col');
        front.appendChild(this.medicalHeader(item, medical));
        const frontGrid = el('div', 'mp-medical-card__grid');
        frontGrid.appendChild(this.stat(t('Grupo sanguíneo'), medical.bloodType || '—'));
        frontGrid.appendChild(this.stat(t('Donante'), medical.organDonor ? t('Sí') : t('No')));
        front.appendChild(frontGrid);
        front.appendChild(this.flipRow(t('Ver reverso'), 'flip'));

        const back = el('div', 'flex h-full flex-col');
        back.appendChild(this.medicalHeader(item, medical));
        back.appendChild(this.medicalGrid(item, medical));
        back.appendChild(this.medicalActions(item, medical));
        if (medical.notes) {
            back.appendChild(el('p', 'relative z-10 mt-3 whitespace-pre-wrap text-[13px] leading-relaxed text-on-surface-variant', medical.notes));
        }
        back.appendChild(this.flipRow(t('Volver al frente'), 'undo'));

        const card = createFlipCard({
            faceClassName: 'mp-medical-card',
            dataset: { medicalId: item.id },
            front,
            back,
            flipped: this.flippedMedicalId === item.id,
        });
        card.classList.add('is-selected');

        card.querySelectorAll('[data-deck-flip]').forEach((button) => {
            button.addEventListener('click', (event) => {
                event.preventDefault();
                event.stopPropagation();
                const next = !card.classList.contains('is-flipped');
                setDeckFlipped(card, next);
                this.flippedMedicalId = next ? item.id : null;
            });
        });

        return card;
    }

    medicalHeader(item, medical) {
        const expired = isExpired(item.expires_at);
        const head = el('div', 'mp-medical-card__head');
        const names = el('div', 'min-w-0');
        names.appendChild(el('p', 'mp-medical-card__title', item.metadata?.title || t('Carnet médico')));
        names.appendChild(el('p', 'mp-medical-card__holder', medical.holder || t('Sin titular')));
        if (window.mypassSharedItemIds?.has(item.id)) {
            names.appendChild(el('span', 'mp-badge mp-badge-primary mt-1', t('Compartido')));
        }
        head.appendChild(names);
        const badge = el('span', 'mp-badge mp-badge-primary shrink-0');
        badge.textContent = expired ? t('Vencido') : t('Carnet médico');
        head.appendChild(badge);
        return head;
    }

    medicalGrid(item, medical) {
        const contact = medical.emergencyContacts.filter((entry) => entry.name || entry.phone)[0];
        const grid = el('div', 'mp-medical-card__grid');
        grid.appendChild(this.stat(t('Grupo sanguíneo'), medical.bloodType || '—'));
        grid.appendChild(this.stat(t('Donante'), medical.organDonor ? t('Sí') : t('No')));
        if (medical.allergies.length > 0) {
            grid.appendChild(this.stat(t('Alergias'), medical.allergies.join(', '), true));
        }
        if (medical.conditions.length > 0) {
            grid.appendChild(this.stat(t('Condiciones'), medical.conditions.join(', '), true));
        }
        const scheduledMeds = medical.medicationSchedule.filter((entry) => entry.name);
        if (scheduledMeds.length > 0) {
            grid.appendChild(this.stat(
                t('Medicamentos y horarios'),
                scheduledMeds.map((entry) => [
                    entry.name,
                    entry.dose,
                    entry.times?.length ? `(${entry.times.join(', ')})` : '',
                ].filter(Boolean).join(' ')).join(' · '),
                true,
            ));
        }
        const nextAppointment = medical.appointments
            .filter((entry) => entry.title && entry.date)
            .sort((a, b) => `${a.date} ${a.time || ''}`.localeCompare(`${b.date} ${b.time || ''}`))[0];
        if (nextAppointment) {
            grid.appendChild(this.stat(
                t('Próxima cita'),
                [nextAppointment.title, nextAppointment.date, nextAppointment.time, nextAppointment.location]
                    .filter(Boolean)
                    .join(' · '),
                true,
            ));
        }
        if (contact) {
            grid.appendChild(this.stat(
                t('Contacto de emergencia'),
                [contact.name, contact.relation, contact.phone].filter(Boolean).join(' · '),
                true,
            ));
        }
        if (medical.insurance.provider || medical.insurance.policyNumber) {
            grid.appendChild(this.stat(
                t('Seguro'),
                [medical.insurance.provider, medical.insurance.policyNumber].filter(Boolean).join(' · '),
                true,
            ));
        }
        if (item.expires_at) {
            grid.appendChild(this.stat(
                t('Vigencia'),
                formatDate(item.expires_at, locale()),
                true,
            ));
        }
        return grid;
    }

    medicalActions(item, medical) {
        const actions = el('div', 'mp-medical-card__actions');
        actions.appendChild(this.actionButton(t('Presentar carnet'), 'present', 'badge'));
        actions.appendChild(this.actionButton(t('Editar'), 'edit', 'edit'));
        if (medicalCalendar(item, medical)) {
            actions.appendChild(this.actionButton(t('Agregar al calendario'), 'calendar', 'calendar_month'));
        }
        if (this.options.canShare?.(item) && item.state !== 'transferred') {
            actions.appendChild(this.actionButton(t('Compartir'), 'share', 'send'));
        }
        if (item.blob_id) {
            actions.appendChild(this.actionButton(t('Ver adjunto'), 'open', 'visibility'));
        }
        actions.appendChild(this.actionButton(t('Eliminar'), 'delete', 'delete', 'mp-btn-quiet'));
        return actions;
    }

    flipRow(label, iconName) {
        const row = el('div', 'mt-auto flex justify-end pt-4');
        const button = el('button', 'mp-deck-flip');
        button.type = 'button';
        button.dataset.deckFlip = 'true';
        button.appendChild(icon(iconName, 'text-[18px]'));
        button.appendChild(document.createTextNode(label));
        row.appendChild(button);
        return row;
    }

    stat(label, value, wide = false) {
        const node = el('div', `mp-medical-card__stat${wide ? ' mp-medical-card__wide' : ''}`);
        node.appendChild(el('span', 'mp-medical-card__label', label));
        node.appendChild(el('span', 'mp-medical-card__value', value));
        return node;
    }

    actionButton(label, actionName, iconName, extraClass = 'mp-btn-secondary') {
        const node = button(label, `mp-btn ${extraClass} mp-btn-sm`);
        node.dataset.medicalAction = actionName;
        node.replaceChildren(icon(iconName, 'text-[18px]'), document.createTextNode(label));
        return node;
    }

    present(item) {
        if (!this.presentation) {
            return;
        }

        const medical = medicalFromItem(item);
        const contact = medical.emergencyContacts.find((candidate) => candidate.name || candidate.phone);
        const insurance = [medical.insurance.provider, medical.insurance.plan, medical.insurance.policyNumber]
            .filter(Boolean)
            .join(' · ');
        const doctor = [medical.doctor.name, medical.doctor.clinic, medical.doctor.phone]
            .filter(Boolean)
            .join(' · ');

        this.presentingItem = item;
        document.getElementById('medical-presentation-title').textContent = item.metadata?.title || t('Carnet médico');
        document.getElementById('medical-presentation-holder').textContent = [
            medical.holder,
            medical.birthDate ? tf('Nacimiento: :date', { date: formatDate(medical.birthDate, locale()) }) : '',
        ].filter(Boolean).join(' · ');
        document.getElementById('medical-presentation-blood').textContent = medical.bloodType || '—';
        document.getElementById('medical-presentation-donor').textContent = medical.organDonor ? t('Sí') : t('No');
        document.getElementById('medical-presentation-allergies').textContent = medical.allergies.join(', ') || t('Sin alergias registradas');
        document.getElementById('medical-presentation-conditions').textContent = [
            medical.conditions.length ? tf('Condiciones: :value', { value: medical.conditions.join(', ') }) : '',
            medical.medications.length ? tf('Medicamentos: :value', { value: medical.medications.join(', ') }) : '',
        ].filter(Boolean).join(' · ') || t('Sin datos');
        document.getElementById('medical-presentation-contact').textContent = contact
            ? [contact.name, contact.relation, contact.phone].filter(Boolean).join(' · ')
            : t('Sin contacto registrado');
        document.getElementById('medical-presentation-insurance').textContent = insurance || t('Sin seguro registrado');
        document.getElementById('medical-presentation-doctor').textContent = doctor || t('Sin médico registrado');

        this.presentation.showModal();
        this.presentation.requestFullscreen?.().catch(() => {});
        this.requestWakeLock();
    }

    async requestWakeLock() {
        try {
            if ('wakeLock' in navigator) {
                this.wakeLock = await navigator.wakeLock.request('screen');
            }
        } catch {
            this.wakeLock = null;
        }
    }

    releasePresentation() {
        this.wakeLock?.release?.().catch(() => {});
        this.wakeLock = null;
        if (document.fullscreenElement) {
            document.exitFullscreen?.().catch(() => {});
        }
        this.presentingItem = null;
    }

    closePresentation() {
        if (this.presentation?.open) {
            this.presentation.close();
        }
        this.releasePresentation();
    }
}
