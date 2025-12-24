import { useState } from 'react';
import { Header } from '@/components/Header';
import { WorkflowFiltersBar } from '@/components/WorkflowFilters';
import { WorkflowTable } from '@/components/WorkflowTable';
import { Pagination } from '@/components/Pagination';
import { AccessBadge } from '@/components/AccessBadge';
import { useWorkflows } from '@/hooks/useWorkflows';
import { useAuth } from '@/contexts/AuthContext';
import { appConfig } from '@/config/app.config';
import type { WorkflowFilters } from '@/types/workflow';

export default function Dashboard() {
  const [filters, setFilters] = useState<WorkflowFilters>({});
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState<number>(appConfig.pagination.defaultPageSize);
  const { hasAdminAccess, getAccessibleCSIs } = useAuth();

  const { data, isLoading, error, isError } = useWorkflows(filters, page, pageSize);
  
  // Debug logging
  console.log('[Dashboard] State:', { 
    isLoading, 
    isError, 
    hasData: !!data, 
    dataLength: data?.data?.length || 0,
    total: data?.total || 0,
    error: error?.message 
  });
  
  if (data) {
    console.log('[Dashboard] Workflows data:', data);
  }
  if (error) {
    console.error('[Dashboard] Error loading workflows:', error);
  }

  const handlePageSizeChange = (size: number) => {
    setPageSize(size);
    setPage(1);
  };

  const accessibleCSIs = getAccessibleCSIs();
  const isAdmin = hasAdminAccess();

  return (
    <div className="min-h-screen bg-background">
      <Header />
      <main className="w-full px-4 sm:px-6 lg:px-8 py-6 space-y-6">
        <div className="flex items-center justify-between flex-wrap gap-4">
          <div>
            <div className="flex items-center gap-3">
              <h2 className="text-2xl font-bold">Workflows</h2>
              <AccessBadge />
            </div>
            <p className="text-muted-foreground">
              {isAdmin 
                ? 'Viewing all security scanning pipelines' 
                : `Viewing workflows for ${Array.isArray(accessibleCSIs) ? accessibleCSIs.length : 0} CSI(s)`
              }
            </p>
          </div>
        </div>

        <div className="bg-card rounded-lg border p-4">
          <WorkflowFiltersBar filters={filters} onFiltersChange={setFilters} />
        </div>

        {isError && (
          <div className="bg-destructive/10 border border-destructive rounded-lg p-4">
            <p className="text-destructive font-medium">Error loading workflows</p>
            <p className="text-sm text-destructive/80 mt-1">{error?.message || 'Unknown error'}</p>
            <p className="text-xs text-muted-foreground mt-2">Check browser console for details</p>
          </div>
        )}

        <WorkflowTable workflows={data?.data || []} isLoading={isLoading} />

        {data && (
          <Pagination
            page={data.page}
            pageSize={data.pageSize}
            total={data.total}
            totalPages={data.totalPages}
            onPageChange={setPage}
            onPageSizeChange={handlePageSizeChange}
          />
        )}
      </main>
    </div>
  );
}
