import { useState, useEffect } from 'react';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import { Input } from '@/components/ui/input';
import { Button } from '@/components/ui/button';
import { Toggle } from '@/components/ui/toggle';
import { X, Search, Filter } from 'lucide-react';
import { useCSIs, useComponents, useBuildIds, useScanningTools, useQueuedCount } from '@/hooks/useWorkflows';
import { useAuth } from '@/contexts/AuthContext';
import { appConfig } from '@/config/app.config';
import type { WorkflowFilters } from '@/types/workflow';

interface WorkflowFiltersProps {
  filters: WorkflowFilters;
  onFiltersChange: (filters: WorkflowFilters) => void;
}

export function WorkflowFiltersBar({ filters, onFiltersChange }: WorkflowFiltersProps) {
  const { getAccessibleCSIs } = useAuth();
  const accessibleCSIs = getAccessibleCSIs();
  
  const { data: csis = [] } = useCSIs(accessibleCSIs);
  const { data: components = [] } = useComponents(filters.csi);
  const { data: buildIds = [] } = useBuildIds(filters.csi, filters.componentName);
  const { data: scanningTools = [] } = useScanningTools(filters.csi, filters.componentName);
  const { data: queuedCount = 0 } = useQueuedCount(accessibleCSIs, filters);

  const [searchValue, setSearchValue] = useState(filters.search || '');

  useEffect(() => {
    const timer = setTimeout(() => {
      if (searchValue !== filters.search) {
        onFiltersChange({ ...filters, search: searchValue || undefined });
      }
    }, 300);
    return () => clearTimeout(timer);
  }, [searchValue]);

  const handleCSIChange = (value: string) => {
    onFiltersChange({
      ...filters,
      csi: value === 'all' ? undefined : value,
      componentName: undefined,
      buildId: undefined,
      scanningTool: undefined,
    });
  };

  const handleComponentChange = (value: string) => {
    onFiltersChange({
      ...filters,
      componentName: value === 'all' ? undefined : value,
      buildId: undefined,
      scanningTool: undefined,
    });
  };

  const handleBuildIdChange = (value: string) => {
    onFiltersChange({
      ...filters,
      buildId: value === 'all' ? undefined : value,
    });
  };

  const handleScanningToolChange = (value: string) => {
    onFiltersChange({
      ...filters,
      scanningTool: value === 'all' ? undefined : value,
    });
  };

  const handleStatusChange = (value: string) => {
    const newStatus = value === 'all' ? undefined : value as any;
    // If selecting a specific status (not "all"), clear the excludeStatus filter
    // since it's no longer relevant
    onFiltersChange({
      ...filters,
      status: newStatus,
      excludeStatus: newStatus ? undefined : filters.excludeStatus,
    });
  };

  const handleHideQueuedChange = (pressed: boolean) => {
    onFiltersChange({
      ...filters,
      excludeStatus: pressed ? 'QUEUED' : undefined,
    });
  };

  const clearFilters = () => {
    setSearchValue('');
    onFiltersChange({});
  };

  const hasActiveFilters = Object.values(filters).some(v => v !== undefined);

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-2">
        <Filter className="h-4 w-4 text-muted-foreground" />
        <span className="text-sm font-medium">Filters</span>
        {hasActiveFilters && (
          <Button
            variant="ghost"
            size="sm"
            onClick={clearFilters}
            className="h-6 px-2 text-xs"
          >
            <X className="h-3 w-3 mr-1" />
            Clear all
          </Button>
        )}
      </div>

      <div className={`grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 ${!filters.status || filters.status === 'all' ? 'xl:grid-cols-7' : 'xl:grid-cols-6'} gap-3`}>
        {/* Search */}
        <div className="relative xl:col-span-[1.7]">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <Input
            placeholder="Search workflow ID, branch, commit..."
            value={searchValue}
            onChange={(e) => setSearchValue(e.target.value)}
            className="pl-9"
          />
        </div>

        {/* CSI */}
        <Select value={filters.csi || 'all'} onValueChange={handleCSIChange}>
          <SelectTrigger className="bg-background">
            <SelectValue placeholder="All CSIs" />
          </SelectTrigger>
          <SelectContent className="bg-popover z-50">
            <SelectItem value="all">All CSIs</SelectItem>
            {csis.map(csi => (
              <SelectItem key={csi.id} value={csi.id}>
                {csi.id === csi.name ? csi.id : `${csi.id} - ${csi.name}`}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>

        {/* Component */}
        <Select 
          value={filters.componentName || 'all'} 
          onValueChange={handleComponentChange}
          disabled={!filters.csi}
        >
          <SelectTrigger className="bg-background">
            <SelectValue placeholder={filters.csi ? "All Components" : "Select CSI first"} />
          </SelectTrigger>
          <SelectContent className="bg-popover z-50">
            <SelectItem value="all">All Components</SelectItem>
            {components.map(comp => (
              <SelectItem key={comp} value={comp}>{comp}</SelectItem>
            ))}
          </SelectContent>
        </Select>

        {/* Build ID */}
        <Select 
          value={filters.buildId || 'all'} 
          onValueChange={handleBuildIdChange}
          disabled={!filters.componentName}
        >
          <SelectTrigger className="bg-background">
            <SelectValue placeholder={filters.componentName ? "All Builds" : "Select Component"} />
          </SelectTrigger>
          <SelectContent className="bg-popover z-50">
            <SelectItem value="all">All Builds</SelectItem>
            {buildIds.map(id => (
              <SelectItem key={id} value={id}>{id}</SelectItem>
            ))}
          </SelectContent>
        </Select>

        {/* Scanning Tool */}
        <Select 
          value={filters.scanningTool || 'all'} 
          onValueChange={handleScanningToolChange}
        >
          <SelectTrigger className="bg-background">
            <SelectValue placeholder="All Tools" />
          </SelectTrigger>
          <SelectContent className="bg-popover z-50">
            <SelectItem value="all">All Tools</SelectItem>
            {scanningTools.map(tool => (
              <SelectItem key={tool} value={tool}>{tool}</SelectItem>
            ))}
          </SelectContent>
        </Select>

        {/* Status */}
        <Select value={filters.status || 'all'} onValueChange={handleStatusChange}>
          <SelectTrigger className="bg-background">
            <SelectValue placeholder="All Statuses" />
          </SelectTrigger>
          <SelectContent className="bg-popover z-50">
            <SelectItem value="all">All Statuses</SelectItem>
            {appConfig.workflowStatuses.map(status => (
              <SelectItem key={status.value} value={status.value}>
                {status.label}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>

        {/* Hide Queued Toggle - Only show when Status is "All Statuses" */}
        {(!filters.status || filters.status === 'all') && (
          <Toggle
            pressed={filters.excludeStatus === 'QUEUED'}
            onPressedChange={handleHideQueuedChange}
            variant="outline"
            size="default"
            className="w-full"
            aria-label={filters.excludeStatus === 'QUEUED' ? `Show ${queuedCount} queued` : `Hide ${queuedCount} queued`}
          >
            {filters.excludeStatus === 'QUEUED' 
              ? `Show ${queuedCount} queued` 
              : `Hide ${queuedCount} queued`}
          </Toggle>
        )}
      </div>
    </div>
  );
}
