import { useState, useEffect } from 'react';
import { Header } from '@/components/Header';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { useStatistics, useCSIs } from '@/hooks/useWorkflows';
import { useAuth } from '@/contexts/AuthContext';
import { 
  BarChart, 
  Bar, 
  LineChart, 
  Line, 
  PieChart, 
  Pie, 
  Cell, 
  XAxis, 
  YAxis, 
  CartesianGrid, 
  Tooltip, 
  Legend, 
  ResponsiveContainer 
} from 'recharts';
import { Checkbox } from '@/components/ui/checkbox';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { TrendingUp, TrendingDown, Clock, AlertCircle, CheckCircle, PlayCircle, PauseCircle } from 'lucide-react';

const COLORS = ['#0088FE', '#00C49F', '#FFBB28', '#FF8042', '#8884d8', '#82ca9d'];

type TimeRange = '1h' | '3h' | '12h' | '1d' | '2d' | '7d' | '30d' | '6m' | '1y';

const TIME_RANGE_OPTIONS: { value: TimeRange; label: string }[] = [
  { value: '1h', label: 'Last Hour' },
  { value: '3h', label: 'Last 3 Hours' },
  { value: '12h', label: 'Last 12 Hours' },
  { value: '1d', label: 'Last 1 Day' },
  { value: '2d', label: 'Last 2 Days' },
  { value: '7d', label: 'Last 7 Days' },
  { value: '30d', label: 'Last 30 Days' },
  { value: '6m', label: 'Last 6 Months' },
  { value: '1y', label: 'Last Year' },
];

export default function Overview() {
  const { getAccessibleCSIs } = useAuth();
  const accessibleCSIs = getAccessibleCSIs();
  const { data: csis = [], isLoading: csisLoading } = useCSIs(accessibleCSIs);
  
  const [selectedCsiIds, setSelectedCsiIds] = useState<string[]>([]);
  const [timeRange, setTimeRange] = useState<TimeRange>('30d');
  
  // Set all CSIs as selected by default when they load
  useEffect(() => {
    if (csis.length > 0 && selectedCsiIds.length === 0) {
      const allCsiIds = csis.map(c => c.id);
      setSelectedCsiIds(allCsiIds);
      console.log('[Overview] Setting default CSIs:', allCsiIds);
    }
  }, [csis, selectedCsiIds.length]);
  
  // If no CSIs selected, use all accessible CSIs
  const csiIdsForQuery = selectedCsiIds.length > 0 ? selectedCsiIds : undefined;
  const { data: statistics, isLoading: statsLoading, error: statsError } = useStatistics(csiIdsForQuery, timeRange);
  
  // Debug logging
  useEffect(() => {
    console.log('[Overview] Statistics state:', {
      csiIdsForQuery,
      isLoading: statsLoading,
      hasStatistics: !!statistics,
      totalWorkflows: statistics?.totalWorkflows,
      workflowsByStatus: statistics?.workflowsByStatus,
      workflowsByStatusKeys: statistics?.workflowsByStatus ? Object.keys(statistics.workflowsByStatus) : [],
      workflowsOverTimeLength: statistics?.workflowsOverTime?.length,
      error: statsError?.message,
    });
    if (statistics) {
      console.log('[Overview] Full statistics data:', JSON.stringify(statistics, null, 2));
    }
  }, [csiIdsForQuery, statistics, statsLoading, statsError]);
  
  const isLoading = csisLoading || statsLoading;
  
  const handleCsiToggle = (csiId: string, checked: boolean) => {
    if (checked) {
      setSelectedCsiIds([...selectedCsiIds, csiId]);
    } else {
      setSelectedCsiIds(selectedCsiIds.filter(id => id !== csiId));
    }
  };
  
  const handleSelectAll = (checked: boolean) => {
    if (checked) {
      const allCsiIds = Array.isArray(accessibleCSIs) && accessibleCSIs !== 'all' 
        ? accessibleCSIs 
        : (csis.length > 0 ? csis.map(c => c.id) : []);
      setSelectedCsiIds(allCsiIds);
    } else {
      setSelectedCsiIds([]);
    }
  };
  
  const allSelected = selectedCsiIds.length > 0 && 
    ((Array.isArray(accessibleCSIs) && accessibleCSIs !== 'all')
      ? selectedCsiIds.length === accessibleCSIs.length 
      : (csis.length > 0 && selectedCsiIds.length === csis.length));
  
  // Prepare chart data
  const statusData = statistics?.workflowsByStatus ? Object.entries(statistics.workflowsByStatus).map(([status, count]) => ({
    name: status,
    value: count
  })) : [];
  
  const csiData = statistics?.workflowsByCsi ? Object.entries(statistics.workflowsByCsi)
    .slice(0, 10)
    .map(([csi, count]) => ({
      name: csi,
      value: count
    })) : [];
  
  const componentData = statistics?.workflowsByComponent ? Object.entries(statistics.workflowsByComponent)
    .slice(0, 10)
    .map(([component, count]) => ({
      name: component,
      value: count
    })) : [];
  
  const toolData = statistics?.workflowsByScanningTool ? Object.entries(statistics.workflowsByScanningTool).map(([tool, count]) => ({
    name: tool,
    value: count
  })) : [];
  
  const timeSeriesData = statistics?.workflowsOverTime || [];
  
  const failureRateData = statistics?.failureRateByComponent ? Object.entries(statistics.failureRateByComponent)
    .slice(0, 10)
    .map(([component, count]) => ({
      name: component,
      failures: count
    })) : [];
  
  const avgDurationData = statistics?.averageDurationByComponent ? Object.entries(statistics.averageDurationByComponent)
    .slice(0, 10)
    .map(([component, avgSeconds]) => ({
      name: component,
      avgMinutes: Math.round((avgSeconds || 0) / 60 * 10) / 10
    })) : [];

  return (
    <div className="min-h-screen bg-background">
      <Header />
      <main className="w-full px-4 sm:px-6 lg:px-8 py-6 space-y-6">
        <div className="flex items-center justify-between flex-wrap gap-4">
          <div>
            <h2 className="text-2xl font-bold">Overview & Statistics</h2>
            <p className="text-muted-foreground">
              Comprehensive analytics and insights for workflow executions
            </p>
          </div>
          
          {/* CSI Filter */}
          <Card className="p-4">
            <div className="space-y-3">
              <div className="flex items-center space-x-2">
                <Checkbox
                  id="select-all-csis"
                  checked={allSelected}
                  onCheckedChange={handleSelectAll}
                />
                <Label htmlFor="select-all-csis" className="text-sm font-medium cursor-pointer">
                  All CSIs ({selectedCsiIds.length} selected)
                </Label>
              </div>
              <div className="flex flex-wrap gap-3 max-w-md">
                {csis.map(csi => (
                  <div key={csi.id} className="flex items-center space-x-2">
                    <Checkbox
                      id={`csi-${csi.id}`}
                      checked={selectedCsiIds.includes(csi.id)}
                      onCheckedChange={(checked) => handleCsiToggle(csi.id, checked as boolean)}
                    />
                    <Label 
                      htmlFor={`csi-${csi.id}`} 
                      className="text-sm cursor-pointer"
                    >
                      {csi.id === csi.name ? csi.id : `${csi.id} - ${csi.name}`}
                    </Label>
                  </div>
                ))}
              </div>
            </div>
          </Card>
        </div>

        {statsError ? (
          <Card>
            <CardContent className="p-6">
              <p className="text-destructive font-medium">Error loading statistics</p>
              <p className="text-sm text-muted-foreground mt-2">
                {statsError instanceof Error ? statsError.message : 'Unknown error'}
              </p>
              <p className="text-xs text-muted-foreground mt-2">
                Please check that the backend is running and the statistics endpoint is accessible.
              </p>
            </CardContent>
          </Card>
        ) : isLoading ? (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
            {Array.from({ length: 8 }).map((_, i) => (
              <Card key={i}>
                <CardHeader>
                  <Skeleton className="h-4 w-24" />
                </CardHeader>
                <CardContent>
                  <Skeleton className="h-8 w-16" />
                </CardContent>
              </Card>
            ))}
          </div>
        ) : statistics ? (
          <>
            {/* Summary Cards */}
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
              <Card>
                <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                  <CardTitle className="text-sm font-medium">Total Workflows</CardTitle>
                  <TrendingUp className="h-4 w-4 text-muted-foreground" />
                </CardHeader>
                <CardContent>
                  <div className="text-2xl font-bold">
                    {statistics?.totalWorkflows !== undefined ? statistics.totalWorkflows.toLocaleString() : '0'}
                  </div>
                </CardContent>
              </Card>
              
              <Card>
                <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                  <CardTitle className="text-sm font-medium">Completed</CardTitle>
                  <CheckCircle className="h-4 w-4 text-green-500" />
                </CardHeader>
                <CardContent>
                  <div className="text-2xl font-bold text-green-600">
                    {(statistics.totalCompletedWorkflows || 0).toLocaleString()}
                  </div>
                </CardContent>
              </Card>
              
              <Card>
                <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                  <CardTitle className="text-sm font-medium">Failed</CardTitle>
                  <AlertCircle className="h-4 w-4 text-red-500" />
                </CardHeader>
                <CardContent>
                  <div className="text-2xl font-bold text-red-600">
                    {(statistics.totalFailedWorkflows || 0).toLocaleString()}
                  </div>
                </CardContent>
              </Card>
              
              <Card>
                <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                  <CardTitle className="text-sm font-medium">Running</CardTitle>
                  <PlayCircle className="h-4 w-4 text-blue-500" />
                </CardHeader>
                <CardContent>
                  <div className="text-2xl font-bold text-blue-600">
                    {(statistics.totalRunningWorkflows || 0).toLocaleString()}
                  </div>
                </CardContent>
              </Card>
              
              <Card>
                <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                  <CardTitle className="text-sm font-medium">Queued</CardTitle>
                  <PauseCircle className="h-4 w-4 text-yellow-500" />
                </CardHeader>
                <CardContent>
                  <div className="text-2xl font-bold text-yellow-600">
                    {(statistics.totalQueuedWorkflows || 0).toLocaleString()}
                  </div>
                </CardContent>
              </Card>
              
              <Card>
                <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                  <CardTitle className="text-sm font-medium">Avg Duration</CardTitle>
                  <Clock className="h-4 w-4 text-muted-foreground" />
                </CardHeader>
                <CardContent>
                  <div className="text-2xl font-bold">
                    {Math.round((statistics.averageDurationSeconds || 0) / 60)} min
                  </div>
                </CardContent>
              </Card>
              
              <Card>
                <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                  <CardTitle className="text-sm font-medium">Success Rate</CardTitle>
                  <TrendingUp className="h-4 w-4 text-muted-foreground" />
                </CardHeader>
                <CardContent>
                  <div className="text-2xl font-bold">
                    {(statistics.totalWorkflows || 0) > 0
                      ? Math.round(((statistics.totalCompletedWorkflows || 0) / (statistics.totalWorkflows || 1)) * 100)
                      : 0}%
                  </div>
                </CardContent>
              </Card>
              
              <Card>
                <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                  <CardTitle className="text-sm font-medium">Failure Rate</CardTitle>
                  <TrendingDown className="h-4 w-4 text-muted-foreground" />
                </CardHeader>
                <CardContent>
                  <div className="text-2xl font-bold text-red-600">
                    {(statistics.totalWorkflows || 0) > 0
                      ? Math.round(((statistics.totalFailedWorkflows || 0) / (statistics.totalWorkflows || 1)) * 100)
                      : 0}%
                  </div>
                </CardContent>
              </Card>
            </div>

            {/* Charts Row 1 */}
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
              {/* Workflows Over Time */}
              <Card>
                <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                  <CardTitle>Workflows Over Time</CardTitle>
                  <Select value={timeRange} onValueChange={(value) => setTimeRange(value as TimeRange)}>
                    <SelectTrigger className="w-[180px]">
                      <SelectValue placeholder="Select time range" />
                    </SelectTrigger>
                    <SelectContent>
                      {TIME_RANGE_OPTIONS.map((option) => (
                        <SelectItem key={option.value} value={option.value}>
                          {option.label}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                </CardHeader>
                <CardContent>
                  {timeSeriesData.length > 0 ? (
                    <ResponsiveContainer width="100%" height={300}>
                      <LineChart data={timeSeriesData}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis 
                          dataKey="date" 
                          tickFormatter={(value) => {
                            // Format based on time range
                            if (timeRange === '1h' || timeRange === '3h' || timeRange === '12h' || timeRange === '1d' || timeRange === '2d') {
                              // Hour-based: show HH:mm
                              const date = new Date(value);
                              return `${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`;
                            } else if (timeRange === '7d' || timeRange === '30d') {
                              // Day-based: show M/D
                              const date = new Date(value);
                              return `${date.getMonth() + 1}/${date.getDate()}`;
                            } else if (timeRange === '6m') {
                              // Weekly: show M/D
                              const date = new Date(value);
                              return `${date.getMonth() + 1}/${date.getDate()}`;
                            } else {
                              // Yearly: show M/YYYY
                              const date = new Date(value);
                              return `${date.getMonth() + 1}/${date.getFullYear()}`;
                            }
                          }}
                        />
                        <YAxis />
                        <Tooltip />
                        <Legend />
                        <Line type="monotone" dataKey="count" stroke="#8884d8" name="Total" />
                        <Line type="monotone" dataKey="completed" stroke="#00C49F" name="Completed" />
                        <Line type="monotone" dataKey="failed" stroke="#FF8042" name="Failed" />
                        <Line type="monotone" dataKey="running" stroke="#0088FE" name="Running" />
                      </LineChart>
                    </ResponsiveContainer>
                  ) : (
                    <div className="h-[300px] flex items-center justify-center text-muted-foreground">
                      No time series data available
                    </div>
                  )}
                </CardContent>
              </Card>

              {/* Status Distribution */}
              <Card>
                <CardHeader>
                  <CardTitle>Status Distribution</CardTitle>
                </CardHeader>
                <CardContent>
                  {statusData.length > 0 ? (
                    <ResponsiveContainer width="100%" height={300}>
                      <PieChart>
                        <Pie
                          data={statusData}
                          cx="50%"
                          cy="50%"
                          labelLine={false}
                          label={({ name, percent }) => `${name}: ${(percent * 100).toFixed(0)}%`}
                          outerRadius={80}
                          fill="#8884d8"
                          dataKey="value"
                        >
                          {statusData.map((entry, index) => (
                            <Cell key={`cell-${index}`} fill={COLORS[index % COLORS.length]} />
                          ))}
                        </Pie>
                        <Tooltip />
                      </PieChart>
                    </ResponsiveContainer>
                  ) : (
                    <div className="h-[300px] flex items-center justify-center text-muted-foreground">
                      No status data available
                    </div>
                  )}
                </CardContent>
              </Card>
            </div>

            {/* Charts Row 2 */}
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
              {/* Top CSIs */}
              <Card>
                <CardHeader>
                  <CardTitle>Top CSIs by Workflow Count</CardTitle>
                </CardHeader>
                <CardContent>
                  <ResponsiveContainer width="100%" height={300}>
                    <BarChart data={csiData}>
                      <CartesianGrid strokeDasharray="3 3" />
                      <XAxis dataKey="name" angle={-45} textAnchor="end" height={100} />
                      <YAxis />
                      <Tooltip />
                      <Bar dataKey="value" fill="#8884d8" />
                    </BarChart>
                  </ResponsiveContainer>
                </CardContent>
              </Card>

              {/* Top Components */}
              <Card>
                <CardHeader>
                  <CardTitle>Top Components by Workflow Count</CardTitle>
                </CardHeader>
                <CardContent>
                  {componentData.length > 0 ? (
                    <ResponsiveContainer width="100%" height={300}>
                      <BarChart data={componentData}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis dataKey="name" angle={-45} textAnchor="end" height={100} />
                        <YAxis />
                        <Tooltip />
                        <Bar dataKey="value" fill="#00C49F" />
                      </BarChart>
                    </ResponsiveContainer>
                  ) : (
                    <div className="h-[300px] flex items-center justify-center text-muted-foreground">
                      No component data available
                    </div>
                  )}
                </CardContent>
              </Card>
            </div>

            {/* Charts Row 3 */}
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
              {/* Scanning Tools */}
              <Card>
                <CardHeader>
                  <CardTitle>Workflows by Scanning Tool</CardTitle>
                </CardHeader>
                <CardContent>
                  {toolData.length > 0 ? (
                    <ResponsiveContainer width="100%" height={300}>
                      <BarChart data={toolData} layout="vertical">
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis type="number" />
                        <YAxis dataKey="name" type="category" width={100} />
                        <Tooltip />
                        <Bar dataKey="value" fill="#FFBB28" />
                      </BarChart>
                    </ResponsiveContainer>
                  ) : (
                    <div className="h-[300px] flex items-center justify-center text-muted-foreground">
                      No scanning tool data available
                    </div>
                  )}
                </CardContent>
              </Card>

              {/* Failure Rate by Component */}
              <Card>
                <CardHeader>
                  <CardTitle>Failure Rate by Component (Top 10)</CardTitle>
                </CardHeader>
                <CardContent>
                  {failureRateData.length > 0 ? (
                    <ResponsiveContainer width="100%" height={300}>
                      <BarChart data={failureRateData}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis dataKey="name" angle={-45} textAnchor="end" height={100} />
                        <YAxis />
                        <Tooltip />
                        <Bar dataKey="failures" fill="#FF8042" />
                      </BarChart>
                    </ResponsiveContainer>
                  ) : (
                    <div className="h-[300px] flex items-center justify-center text-muted-foreground">
                      No failure rate data available
                    </div>
                  )}
                </CardContent>
              </Card>
            </div>

            {/* Average Duration by Component */}
            {avgDurationData.length > 0 ? (
              <Card>
                <CardHeader>
                  <CardTitle>Average Duration by Component (Top 10)</CardTitle>
                </CardHeader>
                <CardContent>
                  <ResponsiveContainer width="100%" height={300}>
                    <BarChart data={avgDurationData}>
                      <CartesianGrid strokeDasharray="3 3" />
                      <XAxis dataKey="name" angle={-45} textAnchor="end" height={100} />
                      <YAxis label={{ value: 'Minutes', angle: -90, position: 'insideLeft' }} />
                      <Tooltip />
                      <Bar dataKey="avgMinutes" fill="#82ca9d" />
                    </BarChart>
                  </ResponsiveContainer>
                </CardContent>
              </Card>
            ) : null}
          </>
        ) : (
          <Card>
            <CardContent className="p-6">
              <p className="text-muted-foreground">No statistics available</p>
            </CardContent>
          </Card>
        )}
      </main>
    </div>
  );
}

