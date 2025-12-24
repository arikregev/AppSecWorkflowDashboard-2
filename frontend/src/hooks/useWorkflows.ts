import { useQuery } from '@tanstack/react-query';
import { workflowApi } from '@/services/workflowApi';
import { appConfig } from '@/config/app.config';
import { useAuth } from '@/contexts/AuthContext';
import type { WorkflowFilters } from '@/types/workflow';

export function useWorkflows(
  filters: WorkflowFilters,
  page: number,
  pageSize: number = appConfig.pagination.defaultPageSize
) {
  const { getAccessibleCSIs, isLoading: authLoading, isAuthenticated } = useAuth();
  const accessibleCSIs = getAccessibleCSIs();
  
  console.log('[useWorkflows] Hook called:', { 
    authLoading, 
    isAuthenticated, 
    accessibleCSIs,
    filters,
    page,
    pageSize 
  });
  
  return useQuery({
    queryKey: ['workflows', filters, page, pageSize, accessibleCSIs],
    queryFn: async () => {
      console.log('[useWorkflows] Fetching workflows with filters:', filters, 'page:', page, 'accessibleCSIs:', accessibleCSIs);
      try {
        const result = await workflowApi.getWorkflows(filters, page, pageSize, accessibleCSIs);
        console.log('[useWorkflows] Fetch successful:', result);
        return result;
      } catch (error) {
        console.error('[useWorkflows] Fetch failed:', error);
        throw error;
      }
    },
    enabled: !authLoading && isAuthenticated, // Don't fetch until auth is loaded and user is authenticated
    refetchInterval: appConfig.polling.enabled ? appConfig.polling.intervalMs : false,
    staleTime: 5000,
    retry: 1,
  });
}

export function useWorkflow(id: string) {
  return useQuery({
    queryKey: ['workflow', id],
    queryFn: () => workflowApi.getWorkflow(id),
    enabled: !!id,
    refetchInterval: appConfig.polling.enabled ? appConfig.polling.intervalMs : false,
    staleTime: 5000,
  });
}

export function useCSIs(accessibleCSIs: string[] | 'all') {
  return useQuery({
    queryKey: ['csis', accessibleCSIs],
    queryFn: () => workflowApi.getCSIs(accessibleCSIs),
    staleTime: 60000, // CSIs don't change often
  });
}

export function useComponents(csiId: string | undefined) {
  return useQuery({
    queryKey: ['components', csiId],
    queryFn: () => workflowApi.getComponents(csiId!),
    enabled: !!csiId,
    staleTime: 60000,
  });
}

export function useBuildIds(csiId: string | undefined, componentName: string | undefined) {
  return useQuery({
    queryKey: ['buildIds', csiId, componentName],
    queryFn: () => workflowApi.getBuildIds(csiId!, componentName!),
    enabled: !!csiId && !!componentName,
    staleTime: 30000,
  });
}

export function useScanningTools(csiId: string | undefined, componentName: string | undefined) {
  return useQuery({
    queryKey: ['scanningTools', csiId, componentName],
    queryFn: () => workflowApi.getScanningTools(csiId, componentName),
    enabled: true, // Always enabled - can fetch tools without CSI/component
    staleTime: 30000,
  });
}

export function useQueuedCount(accessibleCSIs: string[] | 'all', currentFilters: WorkflowFilters) {
  const { isLoading: authLoading, isAuthenticated } = useAuth();
  
  // Create filters for queued count - use current filters but override status to QUEUED
  // and don't exclude QUEUED (that would be circular)
  const queuedFilters: WorkflowFilters = {
    ...currentFilters,
    status: 'QUEUED' as any,
    excludeStatus: undefined, // Remove excludeStatus to get accurate count
  };
  
  return useQuery({
    queryKey: ['queuedCount', queuedFilters, accessibleCSIs],
    queryFn: async () => {
      const result = await workflowApi.getWorkflows(queuedFilters, 1, 1, accessibleCSIs);
      return result.total;
    },
    enabled: !authLoading && isAuthenticated,
    staleTime: 10000, // Refresh every 10 seconds
    refetchInterval: appConfig.polling.enabled ? appConfig.polling.intervalMs : false,
  });
}

export function useStatistics(csiIds?: string[], timeRange?: string) {
  const { isLoading: authLoading, isAuthenticated } = useAuth();
  
  return useQuery({
    queryKey: ['statistics', csiIds, timeRange],
    queryFn: async () => {
      console.log('[useStatistics] Fetching statistics with csiIds:', csiIds, 'timeRange:', timeRange);
      try {
        const result = await workflowApi.getStatistics(csiIds, timeRange);
        console.log('[useStatistics] Statistics fetched:', result);
        return result;
      } catch (error) {
        console.error('[useStatistics] Error fetching statistics:', error);
        throw error;
      }
    },
    enabled: !authLoading && isAuthenticated,
    staleTime: 30000, // Refresh every 30 seconds
    refetchInterval: appConfig.polling.enabled ? appConfig.polling.intervalMs : false,
    retry: 1, // Retry once on failure
  });
}
