import type { WorkflowStatus } from '@/config/app.config';

export interface WorkflowInput {
  branch?: string;
  repositoryUrl?: string;
  repository?: string; // snake_case variant
  dtProjectName?: string;
  dt_project_name?: string; // snake_case variant
  dtProjectVersion?: string;
  dt_project_version?: string; // snake_case variant
  commitId?: string;
  commit_id?: string; // snake_case variant
}

export interface Workflow {
  id: string;
  workflowId: string; // CSI:ComponentName:BuildID:ScanningTool
  runId: string;
  csi: string;
  componentName: string;
  buildId: string;
  scanningTool: string;
  repositoryUrl: string;
  branchName: string | null;
  scanType: string | null;
  gitCommitId: string | null;
  status: WorkflowStatus;
  result?: WorkflowResult;
  exception?: WorkflowException;
  requestId: string;
  logs?: string;
  input?: WorkflowInput;
  activities: Activity[];
  createdAt: string;
  updatedAt: string;
  startedAt?: string;
  completedAt?: string;
}

export interface Activity {
  id: string;
  name: string;
  status: ActivityStatus;
  startTime?: string;
  endTime?: string;
  duration?: number; // in milliseconds
  retryCount: number;
  error?: string;
  input?: Record<string, unknown>;
  output?: Record<string, unknown>;
  scheduledTime?: string;
}

export type ActivityStatus = 
  | 'SCHEDULED'
  | 'STARTED'
  | 'COMPLETED'
  | 'FAILED'
  | 'CANCELLED'
  | 'TIMED_OUT';

export interface WorkflowResult {
  success: boolean;
  data?: Record<string, unknown>;
  message?: string;
}

export interface WorkflowException {
  type: string;
  message: string;
  stackTrace?: string;
}

export interface WorkflowFilters {
  csi?: string;
  componentName?: string;
  buildId?: string;
  scanningTool?: string;
  status?: WorkflowStatus;
  excludeStatus?: WorkflowStatus;
  scanType?: string;
  branchName?: string;
  search?: string;
}

export interface PaginatedResponse<T> {
  data: T[];
  total: number;
  page: number;
  pageSize: number;
  totalPages: number;
}

export interface CSI {
  id: string;
  name: string;
  components: string[];
}

export interface Statistics {
  totalWorkflows: number;
  workflowsByStatus: Record<string, number>;
  workflowsByCsi: Record<string, number>;
  workflowsByComponent: Record<string, number>;
  workflowsByScanningTool: Record<string, number>;
  workflowsByScanType: Record<string, number>;
  workflowsOverTime: TimeSeriesData[];
  statusTrends?: StatusTrend[];
  averageDurationSeconds: number;
  totalFailedWorkflows: number;
  totalCompletedWorkflows: number;
  totalRunningWorkflows: number;
  totalQueuedWorkflows: number;
  failureRateByComponent: Record<string, number>;
  averageDurationByComponent: Record<string, number>;
}

export interface TimeSeriesData {
  date: string;
  count: number;
  completed: number;
  failed: number;
  running: number;
}

export interface StatusTrend {
  status: string;
  trend: TimeSeriesData[];
}
