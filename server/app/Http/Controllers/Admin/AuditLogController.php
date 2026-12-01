<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\AdminAuditLog;
use Illuminate\Http\Request;
use Illuminate\View\View;

class AuditLogController extends Controller
{
    public function index(Request $request): View
    {
        $action = is_string($request->query('action')) ? trim($request->query('action')) : '';

        $logs = AdminAuditLog::query()
            ->with(['admin', 'targetUser'])
            ->when($action !== '', fn ($query) => $query->where('action', $action))
            ->latest('id')
            ->paginate(50)
            ->withQueryString();

        return view('admin.audit.index', [
            'logs' => $logs,
            'action' => $action,
            'actions' => AdminAuditLog::query()
                ->distinct()
                ->orderBy('action')
                ->pluck('action'),
        ]);
    }
}
