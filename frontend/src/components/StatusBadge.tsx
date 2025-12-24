import { appConfig, type WorkflowStatus } from '@/config/app.config';
import { cn } from '@/lib/utils';

interface StatusBadgeProps {
  status: WorkflowStatus;
  className?: string;
}

const statusStyles: Record<WorkflowStatus, string> = {
  QUEUED: 'bg-[hsl(var(--status-queued))] text-white',
  RUNNING: 'bg-[hsl(var(--status-running))] text-white animate-pulse',
  COMPLETED: 'bg-[hsl(var(--status-completed))] text-white',
  FAILED: 'bg-[hsl(var(--status-failed))] text-white',
  CANCELLED: 'bg-[hsl(var(--status-cancelled))] text-white',
  TIMED_OUT: 'bg-[hsl(var(--status-timed-out))] text-black',
};

export function StatusBadge({ status, className }: StatusBadgeProps) {
  const statusConfig = appConfig.workflowStatuses.find(s => s.value === status);
  const label = statusConfig?.label || status;

  return (
    <span
      className={cn(
        'inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium',
        statusStyles[status],
        className
      )}
    >
      {status === 'RUNNING' && (
        <span className="mr-1.5 h-2 w-2 rounded-full bg-white/80 animate-pulse" />
      )}
      {label}
    </span>
  );
}
