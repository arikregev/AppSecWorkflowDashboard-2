import type { Workflow, Activity, CSI, PaginatedResponse, WorkflowFilters, WorkflowInput, Statistics } from '@/types/workflow';
import { appConfig } from '@/config/app.config';

const API_BASE_URL = appConfig.api.baseUrl;

// Helper function to get auth token
function getAuthToken(): string | null {
  try {
    const authData = localStorage.getItem('workflow_auth');
    if (authData) {
      const parsed = JSON.parse(authData);
      return parsed.accessToken || null;
    }
  } catch (error) {
    console.error('Error reading auth token:', error);
  }
  return null;
}

// Helper function to build query string
const buildQueryString = (params: Record<string, string | number | undefined>): string => {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      query.append(key, String(value));
    }
  });
  return query.toString();
};

// Helper function for API calls with error handling
async function apiCall<T>(endpoint: string, options: RequestInit = {}): Promise<T> {
  const url = `${API_BASE_URL}${endpoint}`;
  const token = getAuthToken();
  
  console.log(`[API] Calling: ${url}`);
  
  try {
    const response = await fetch(url, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...(token && { 'Authorization': `Bearer ${token}` }),
        ...options.headers,
      },
    });
    
    console.log(`[API] Response status: ${response.status} for ${url}`);

    if (!response.ok) {
      if (response.status === 401) {
        // Handle unauthorized - clear auth and might need to redirect to login
        localStorage.removeItem('workflow_auth');
        throw new Error('Unauthorized');
      }
      if (response.status === 403) {
        throw new Error('Forbidden');
      }
      if (response.status === 404) {
        throw new Error('Not found');
      }
      const errorText = await response.text();
      throw new Error(`API error: ${response.status} ${response.statusText} - ${errorText}`);
    }

    // Handle empty responses
    const contentType = response.headers.get('content-type');
    if (contentType && contentType.includes('application/json')) {
      const text = await response.text();
      if (!text || text.trim() === '') {
        console.log(`[API] Empty response for ${url}`);
        return null as T;
      }
      const data = JSON.parse(text);
      console.log(`[API] Success for ${url}, data:`, data);
      return data;
    }
    
    const data = await response.json();
    console.log(`[API] Success for ${url}, data:`, data);
    return data;
  } catch (error) {
    console.error(`[API] Error for ${url}:`, error);
    throw error;
  }
}

// Helper function to transform API response from snake_case to camelCase
function transformPaginatedResponse<T>(response: any): PaginatedResponse<T> {
  const transformed = {
    data: (response.data || []).map((w: any) => {
      const transformed = transformWorkflow(w);
      console.log('[transformPaginatedResponse] Transformed workflow:', {
        workflowId: transformed.workflowId,
        branchName: transformed.branchName,
        gitCommitId: transformed.gitCommitId,
      });
      return transformed;
    }),
    total: response.total || 0,
    page: response.page || 1,
    pageSize: response.page_size || response.pageSize || 25,
    totalPages: response.total_pages || response.totalPages || 0,
  };
  return transformed;
}

// Helper function to transform workflow from snake_case to camelCase
function transformWorkflow(workflow: any): Workflow {
  // Transform input if present - handle both snake_case and camelCase
  let input: WorkflowInput | undefined = undefined;
  if (workflow.input) {
    input = {
      branch: workflow.input.branch,
      repository: workflow.input.repository,
      repositoryUrl: workflow.input.repositoryUrl || workflow.input.repository_url || workflow.input.repository,
      dtProjectName: workflow.input.dtProjectName || workflow.input.dt_project_name,
      dtProjectVersion: workflow.input.dtProjectVersion || workflow.input.dt_project_version,
      commitId: workflow.input.commitId || workflow.input.commit_id,
      commit_id: workflow.input.commit_id,
      dt_project_name: workflow.input.dt_project_name,
      dt_project_version: workflow.input.dt_project_version,
    };
  }
  
  // Extract repository and branch with fallback to input field
  // Priority: denormalized fields > input.repositoryUrl > input.repository
  const repositoryUrl = workflow.repository_url || workflow.repositoryUrl || 
    (input?.repositoryUrl || input?.repository) || null;
  // Priority: denormalized fields > input.branch
  const branchName = workflow.branch_name || workflow.branchName || 
    input?.branch || null;
  // Priority: denormalized fields > input.commitId > input.commit_id
  const gitCommitId = workflow.git_commit_id || workflow.gitCommitId || 
    (input?.commitId || input?.commit_id) || null;
  
  // Debug logging
  console.log('[transformWorkflow]', {
    workflowId: workflow.workflow_id || workflow.workflowId,
    rawBranch: workflow.branch_name || workflow.branchName,
    rawCommitId: workflow.git_commit_id || workflow.gitCommitId,
    inputBranch: input?.branch,
    inputCommitId: input?.commitId || input?.commit_id,
    finalBranchName: branchName,
    finalGitCommitId: gitCommitId,
  });
  
  return {
    id: workflow.id,
    workflowId: workflow.workflow_id || workflow.workflowId,
    runId: workflow.run_id || workflow.runId,
    csi: workflow.csi,
    componentName: workflow.component_name || workflow.componentName,
    buildId: workflow.build_id || workflow.buildId,
    scanningTool: workflow.scanning_tool || workflow.scanningTool,
    repositoryUrl: repositoryUrl,
    branchName: branchName,
    scanType: workflow.scan_type || workflow.scanType || null,
    gitCommitId: gitCommitId,
    status: workflow.status,
    result: workflow.result,
    exception: workflow.exception,
    requestId: workflow.request_id || workflow.requestId,
    logs: workflow.logs,
    input: input,
    activities: (workflow.activities || []).map(transformActivity),
    createdAt: workflow.created_at || workflow.createdAt,
    updatedAt: workflow.updated_at || workflow.updatedAt,
    startedAt: workflow.started_at || workflow.startedAt,
    completedAt: workflow.completed_at || workflow.completedAt,
  };
}

// Helper function to transform activity from snake_case to camelCase
function transformActivity(activity: any): Activity {
  return {
    id: activity.id,
    name: activity.name,
    status: activity.status,
    startTime: activity.start_time || activity.startTime,
    endTime: activity.end_time || activity.endTime,
    duration: activity.duration,
    retryCount: activity.retry_count || activity.retryCount || 0,
    error: activity.error,
    input: activity.input,
    output: activity.output,
    scheduledTime: activity.scheduled_time || activity.scheduledTime,
  };
}

// Helper function to transform statistics from snake_case to camelCase
function transformStatistics(response: any): Statistics {
  console.log('[transformStatistics] Raw response received:', JSON.stringify(response, null, 2));
  
  if (!response) {
    console.warn('[transformStatistics] Empty response, returning default');
    return createEmptyStatistics();
  }
  
  console.log('[transformStatistics] Transforming response:', JSON.stringify(response, null, 2));
  
  // Handle both snake_case and camelCase responses
  const transformed: Statistics = {
    totalWorkflows: Number(response.total_workflows ?? response.totalWorkflows ?? 0),
    workflowsByStatus: response.workflows_by_status ?? response.workflowsByStatus ?? {},
    workflowsByCsi: response.workflows_by_csi ?? response.workflowsByCsi ?? {},
    workflowsByComponent: response.workflows_by_component ?? response.workflowsByComponent ?? {},
    workflowsByScanningTool: response.workflows_by_scanning_tool ?? response.workflowsByScanningTool ?? {},
    workflowsByScanType: response.workflows_by_scan_type ?? response.workflowsByScanType ?? {},
    workflowsOverTime: Array.isArray(response.workflows_over_time ?? response.workflowsOverTime) 
      ? (response.workflows_over_time ?? response.workflowsOverTime).map((item: any) => ({
          date: item.date ?? '',
          count: Number(item.count ?? 0),
          completed: Number(item.completed ?? 0),
          failed: Number(item.failed ?? 0),
          running: Number(item.running ?? 0),
        }))
      : [],
    averageDurationSeconds: Number(response.average_duration_seconds ?? response.averageDurationSeconds ?? 0),
    totalFailedWorkflows: Number(response.total_failed_workflows ?? response.totalFailedWorkflows ?? 0),
    totalCompletedWorkflows: Number(response.total_completed_workflows ?? response.totalCompletedWorkflows ?? 0),
    totalRunningWorkflows: Number(response.total_running_workflows ?? response.totalRunningWorkflows ?? 0),
    totalQueuedWorkflows: Number(response.total_queued_workflows ?? response.totalQueuedWorkflows ?? 0),
    failureRateByComponent: response.failure_rate_by_component ?? response.failureRateByComponent ?? {},
    averageDurationByComponent: response.average_duration_by_component ?? response.averageDurationByComponent ?? {},
  };
  
  console.log('[transformStatistics] Transformed statistics:', {
    totalWorkflows: transformed.totalWorkflows,
    workflowsByStatus: transformed.workflowsByStatus,
    workflowsByStatusSize: Object.keys(transformed.workflowsByStatus).length,
    workflowsOverTimeLength: transformed.workflowsOverTime.length,
    totalCompleted: transformed.totalCompletedWorkflows,
    totalFailed: transformed.totalFailedWorkflows,
  });
  
  return transformed;
}

function createEmptyStatistics(): Statistics {
  return {
    totalWorkflows: 0,
    workflowsByStatus: {},
    workflowsByCsi: {},
    workflowsByComponent: {},
    workflowsByScanningTool: {},
    workflowsByScanType: {},
    workflowsOverTime: [],
    averageDurationSeconds: 0,
    totalFailedWorkflows: 0,
    totalCompletedWorkflows: 0,
    totalRunningWorkflows: 0,
    totalQueuedWorkflows: 0,
    failureRateByComponent: {},
    averageDurationByComponent: {},
  };
}

export const workflowApi = {
  async getWorkflows(
    filters: WorkflowFilters,
    page: number = 1,
    pageSize: number = 25,
    accessibleCSIs: string[] | 'all' = 'all'
  ): Promise<PaginatedResponse<Workflow>> {
    const params: Record<string, string | number | undefined> = {
      page: page,
      pageSize: pageSize,
    };

    // Add filters if provided
    if (filters.csi) params.csi = filters.csi;
    if (filters.componentName) params.componentName = filters.componentName;
    if (filters.buildId) params.buildId = filters.buildId;
    if (filters.scanningTool) params.scanningTool = filters.scanningTool;
    if (filters.status) params.status = filters.status;
    if (filters.excludeStatus) params.excludeStatus = filters.excludeStatus;
    if (filters.scanType) params.scanType = filters.scanType;
    if (filters.branchName) params.branchName = filters.branchName;
    if (filters.search) params.search = filters.search;

    const queryString = buildQueryString(params);
    const response = await apiCall<any>(`/workflows?${queryString}`);
    return transformPaginatedResponse<Workflow>(response);
  },

  async getWorkflow(id: string): Promise<Workflow | null> {
    try {
      const response = await apiCall<any>(`/workflows/${id}`);
      return transformWorkflow(response);
    } catch (error) {
      if (error instanceof Error && (error.message === 'Not found' || error.message.includes('404'))) {
        return null;
      }
      throw error;
    }
  },

  async getCSIs(accessibleCSIs: string[] | 'all'): Promise<CSI[]> {
    return apiCall<CSI[]>('/csis');
  },

  async getComponents(csiId: string): Promise<string[]> {
    const queryString = buildQueryString({ csiId });
    return apiCall<string[]>(`/components?${queryString}`);
  },

  async getBuildIds(csiId: string, componentName: string): Promise<string[]> {
    const queryString = buildQueryString({ csiId, componentName });
    return apiCall<string[]>(`/buildIds?${queryString}`);
  },

  async getScanningTools(csiId?: string, componentName?: string): Promise<string[]> {
    const params: Record<string, string | undefined> = {};
    if (csiId) params.csiId = csiId;
    if (componentName) params.componentName = componentName;
    const queryString = buildQueryString(params);
    return apiCall<string[]>(`/scanningTools${queryString ? `?${queryString}` : ''}`);
  },

  async getStatistics(csiIds?: string[], timeRange?: string): Promise<Statistics> {
    const params: Record<string, string | undefined> = {};
    if (csiIds && csiIds.length > 0) {
      params.csiIds = csiIds.join(',');
    }
    if (timeRange) {
      params.timeRange = timeRange;
    }
    const queryString = buildQueryString(params);
    const response = await apiCall<any>(`/statistics${queryString ? `?${queryString}` : ''}`);
    console.log('[getStatistics] Raw API response:', response);
    return transformStatistics(response);
  },
};
