<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\Announcement;
use App\Models\User;
use App\Rules\InternalUrl;
use App\Services\AdminAuditLogger;
use App\Services\AnnouncementService;
use App\Services\AppNotifications;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Validation\Rule;
use Illuminate\View\View;

class AnnouncementController extends Controller
{
    public function index(): View
    {
        $announcements = Announcement::query()
            ->with('admin')
            ->latest('id')
            ->paginate(20);

        return view('admin.announcements.index', [
            'announcements' => $announcements,
        ]);
    }

    public function create(AnnouncementService $service): View
    {
        return view('admin.announcements.create', [
            'audienceCounts' => collect(Announcement::AUDIENCES)
                ->mapWithKeys(fn (string $audience) => [$audience => $service->audienceCount($audience)]),
        ]);
    }

    public function store(Request $request, AnnouncementService $service, AdminAuditLogger $audit): RedirectResponse
    {
        $data = $this->validated($request);
        $audienceCount = $service->audienceCount($data['audience']);

        $announcement = Announcement::create([
            'admin_id' => $request->user()->id,
            'title_es' => $data['title_es'],
            'body_es' => $data['body_es'],
            'title_en' => $data['title_en'],
            'body_en' => $data['body_en'],
            'url' => $data['url'] ?? null,
            'audience' => $data['audience'],
            'status' => Announcement::STATUS_QUEUED,
            'audience_count' => $audienceCount,
            'max_user_id' => (int) (User::query()->max('id') ?? 0),
        ]);

        $audit->log($request->user(), 'announcement.queued', null, [
            'announcement_id' => $announcement->id,
            'audience' => $announcement->audience,
            'audience_count' => $audienceCount,
        ]);

        return redirect()
            ->route('admin.announcements.index')
            ->with('status', __('Aviso en cola para :count personas. Se enviará en los próximos minutos.', ['count' => $audienceCount]));
    }

    public function preview(Request $request, AdminAuditLogger $audit): RedirectResponse
    {
        $data = $this->validated($request);
        $user = $request->user();
        [$title, $body] = $this->localizedContent($data, $user->locale);

        AppNotifications::create($user, 'announcement', [
            'announcement_id' => null,
            'title' => '[Prueba] '.$title,
            'body' => $body,
            'url' => $data['url'] ?? null,
        ], '[Prueba] '.$title, $body, $data['url'] ?? null);

        $audit->log($user, 'announcement.preview_sent');

        return back()->with('status', __('Prueba enviada a tu cuenta.'));
    }

    public function cancel(Announcement $announcement, AdminAuditLogger $audit): RedirectResponse
    {
        if (! $announcement->isCancellable()) {
            return back()->withErrors(['announcement' => __('Este aviso ya no se puede cancelar.')]);
        }

        $announcement->forceFill([
            'status' => Announcement::STATUS_CANCELLED,
        ])->save();

        $audit->log(auth()->user(), 'announcement.cancelled', null, [
            'announcement_id' => $announcement->id,
        ]);

        return back()->with('status', __('Aviso cancelado.'));
    }

    /**
     * @return array<string, mixed>
     */
    private function validated(Request $request): array
    {
        return $request->validate([
            'title_es' => ['required', 'string', 'max:160'],
            'body_es' => ['required', 'string', 'max:1000'],
            'title_en' => ['required', 'string', 'max:160'],
            'body_en' => ['required', 'string', 'max:1000'],
            'url' => ['nullable', 'string', 'max:500', new InternalUrl],
            'audience' => ['required', Rule::in(Announcement::AUDIENCES)],
        ]);
    }

    /**
     * @param  array<string, mixed>  $data
     * @return array{0:string,1:string}
     */
    private function localizedContent(array $data, ?string $locale): array
    {
        $english = str_starts_with((string) $locale, 'en');

        return [
            $english ? $data['title_en'] : $data['title_es'],
            $english ? $data['body_en'] : $data['body_es'],
        ];
    }
}
