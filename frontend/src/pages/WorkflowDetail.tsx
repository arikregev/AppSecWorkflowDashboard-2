import { useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { format } from 'date-fns';
import { ArrowLeft, GitBranch, GitCommit, ExternalLink, Clock, AlertCircle, CheckCircle, ChevronDown, ChevronUp } from 'lucide-react';
import { Header } from '@/components/Header';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { StatusBadge } from '@/components/StatusBadge';
import { Skeleton } from '@/components/ui/skeleton';
import { useWorkflow } from '@/hooks/useWorkflows';
import { appConfig } from '@/config/app.config';
import type { Activity } from '@/types/workflow';

function GanttChart({ activities }: { activities: Activity[] }) {
  if (!activities.length) return <p className="text-muted-foreground">No activities</p>;

  // Get all times including current time for running activities
  const now = Date.now();
  const times = activities.flatMap(a => {
    const times = [];
    if (a.startTime) times.push(new Date(a.startTime).getTime());
    if (a.endTime) times.push(new Date(a.endTime).getTime());
    // For running activities without endTime, include current time
    if (!a.endTime && a.status === 'STARTED') {
      times.push(now);
    }
    return times;
  });
  
  // Handle case where no times are available
  if (times.length === 0) {
    // Fallback: use current time as reference
    const fallbackTime = now;
    return (
      <div className="space-y-2">
        {activities.map((activity) => {
          const colors: Record<string, string> = {
            COMPLETED: 'bg-[hsl(var(--gantt-bar-completed))]',
            STARTED: 'bg-[hsl(var(--gantt-bar-started))] animate-pulse',
            FAILED: 'bg-[hsl(var(--gantt-bar-failed))]',
            SCHEDULED: 'bg-[hsl(var(--gantt-bar-scheduled))]',
          };
          return (
            <div key={activity.id} className="flex items-center gap-4">
              <div className="w-40 truncate text-sm font-medium">{activity.name}</div>
              <div className="flex-1 h-8 bg-[hsl(var(--gantt-bg))] rounded relative overflow-hidden">
                <div className={`absolute top-1 bottom-1 rounded ${colors[activity.status] || colors.SCHEDULED}`} style={{ left: '0%', width: activity.status === 'STARTED' ? '50%' : '0%' }} />
              </div>
              <div className="w-20 text-xs text-muted-foreground">
                {activity.duration ? `${(activity.duration / 1000).toFixed(1)}s` : '-'}
              </div>
            </div>
          );
        })}
      </div>
    );
  }
  
  const minTime = Math.min(...times);
  const maxTime = Math.max(...times);
  const range = maxTime - minTime || 1;

  const getBarStyle = (activity: Activity) => {
    const start = activity.startTime ? new Date(activity.startTime).getTime() : minTime;
    // For running activities, use current time but cap at maxTime to prevent overflow
    const end = activity.endTime 
      ? new Date(activity.endTime).getTime() 
      : (activity.status === 'STARTED' ? Math.min(now, maxTime) : start);
    
    const left = ((start - minTime) / range) * 100;
    const calculatedWidth = ((end - start) / range) * 100;
    // Ensure the bar doesn't exceed the container (left + width <= 100%)
    const maxWidth = Math.max(100 - left, 0);
    const width = Math.min(Math.max(calculatedWidth, 2), maxWidth);
    
    const colors: Record<string, string> = {
      COMPLETED: 'bg-[hsl(var(--gantt-bar-completed))]',
      STARTED: 'bg-[hsl(var(--gantt-bar-started))] animate-pulse',
      FAILED: 'bg-[hsl(var(--gantt-bar-failed))]',
      SCHEDULED: 'bg-[hsl(var(--gantt-bar-scheduled))]',
    };
    
    return { left: `${left}%`, width: `${width}%`, colorClass: colors[activity.status] || colors.SCHEDULED };
  };

  return (
    <div className="space-y-2">
      {activities.map((activity) => {
        const { left, width, colorClass } = getBarStyle(activity);
        return (
          <div key={activity.id} className="flex items-center gap-4">
            <div className="w-40 truncate text-sm font-medium">{activity.name}</div>
            <div className="flex-1 h-8 bg-[hsl(var(--gantt-bg))] rounded relative overflow-hidden">
              <div
                className={`absolute top-1 bottom-1 rounded ${colorClass}`}
                style={{ left, width }}
              />
            </div>
            <div className="w-20 text-xs text-muted-foreground">
              {activity.duration ? `${(activity.duration / 1000).toFixed(1)}s` : '-'}
            </div>
          </div>
        );
      })}
    </div>
  );
}

function ExceptionCard({ exception }: { exception: { message: string; stackTrace?: string } }) {
  const [isExpanded, setIsExpanded] = useState(false);
  const defaultVisibleLines = appConfig.exception.defaultVisibleLines;
  
  // Split exception message by newlines
  const messageLines = exception.message.split('\n');
  const hasMoreLines = messageLines.length > defaultVisibleLines;
  const visibleLines = isExpanded ? messageLines : messageLines.slice(0, defaultVisibleLines);
  const displayMessage = visibleLines.join('\n');
  
  return (
    <Card className="border-destructive">
      <CardHeader className="pb-2">
        <CardTitle className="text-sm text-destructive flex items-center gap-2">
          <AlertCircle className="h-4 w-4" /> Exception
        </CardTitle>
      </CardHeader>
      <CardContent className="space-y-2">
        <pre className="text-xs bg-destructive/10 p-3 rounded overflow-auto whitespace-pre-wrap">
          {displayMessage}
          {!isExpanded && hasMoreLines && (
            <span className="text-muted-foreground italic">
              {'\n'}... ({messageLines.length - defaultVisibleLines} more line{messageLines.length - defaultVisibleLines !== 1 ? 's' : ''})
            </span>
          )}
        </pre>
        {hasMoreLines && (
          <Button
            variant="ghost"
            size="sm"
            onClick={() => setIsExpanded(!isExpanded)}
            className="w-full text-xs text-destructive hover:text-destructive hover:bg-destructive/10"
          >
            {isExpanded ? (
              <>
                <ChevronUp className="h-3 w-3 mr-1" />
                Collapse
              </>
            ) : (
              <>
                <ChevronDown className="h-3 w-3 mr-1" />
                Expand ({messageLines.length - defaultVisibleLines} more line{messageLines.length - defaultVisibleLines !== 1 ? 's' : ''})
              </>
            )}
          </Button>
        )}
      </CardContent>
    </Card>
  );
}

export default function WorkflowDetail() {
  const { id } = useParams<{ id: string }>();
  const { data: workflow, isLoading } = useWorkflow(id || '');

  const formatDate = (date?: string) => date ? format(new Date(date), appConfig.dateFormat.display) : '-';

  // Debug logging
  if (workflow) {
    console.log('[WorkflowDetail] Workflow data:', {
      repositoryUrl: workflow.repositoryUrl,
      branchName: workflow.branchName,
      gitCommitId: workflow.gitCommitId,
      input: workflow.input,
    });
  }

  if (isLoading) {
    return (
      <div className="min-h-screen bg-background">
        <Header />
        <main className="w-full px-4 sm:px-6 lg:px-8 py-6 space-y-6">
          <Skeleton className="h-8 w-48" />
          <Skeleton className="h-64 w-full" />
        </main>
      </div>
    );
  }

  if (!workflow) {
    return (
      <div className="min-h-screen bg-background">
        <Header />
        <main className="w-full px-4 sm:px-6 lg:px-8 py-6">
          <p className="text-muted-foreground">Workflow not found</p>
          <Link to="/dashboard"><Button variant="link" className="px-0">Go back</Button></Link>
        </main>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-background">
      <Header />
      <main className="w-full px-4 sm:px-6 lg:px-8 py-6 space-y-6">
        <div className="flex items-center gap-4">
          <Link to="/dashboard">
            <Button variant="ghost" size="icon"><ArrowLeft className="h-4 w-4" /></Button>
          </Link>
          <div className="flex-1">
            <h2 className="text-xl font-bold font-mono">{workflow.workflowId}</h2>
            <div className="flex items-center gap-4 text-sm text-muted-foreground">
              <span>Run ID: <span className="font-mono">{workflow.runId}</span></span>
              <span>Request ID: {workflow.requestId}</span>
            </div>
          </div>
          <StatusBadge status={workflow.status} />
        </div>

        {workflow.input && (
          <Card>
            <CardHeader className="pb-2"><CardTitle className="text-sm">Workflow Input</CardTitle></CardHeader>
            <CardContent className="text-sm">
              <div className="flex flex-wrap items-center gap-4">
                {(workflow.input.repositoryUrl || workflow.input.repository) && (
                  <div className="flex items-center gap-1">
                    <span className="text-muted-foreground">Repository URL:</span>{' '}
                    <a href={workflow.input.repositoryUrl || workflow.input.repository} target="_blank" className="text-primary flex items-center gap-1 hover:underline">
                      {workflow.input.repositoryUrl || workflow.input.repository} <ExternalLink className="h-3 w-3" />
                    </a>
                  </div>
                )}
                {workflow.input.branch && (
                  <div className="flex items-center gap-2">
                    <GitBranch className="h-4 w-4" />
                    <span className="text-muted-foreground">Branch:</span> {workflow.input.branch}
                  </div>
                )}
                {(workflow.input.commitId || workflow.input.commit_id) && (
                  <div className="flex items-center gap-2 font-mono">
                    <GitCommit className="h-4 w-4" />
                    <span className="text-muted-foreground">Commit ID:</span> {workflow.input.commitId || workflow.input.commit_id}
                  </div>
                )}
                {(workflow.input.dtProjectName || workflow.input.dt_project_name) && (
                  <div className="flex items-center gap-1">
                    <span className="text-muted-foreground">DT Project Name:</span> {workflow.input.dtProjectName || workflow.input.dt_project_name}
                  </div>
                )}
                {(workflow.input.dtProjectVersion || workflow.input.dt_project_version) && (
                  <div className="flex items-center gap-1">
                    <span className="text-muted-foreground">DT Project Version:</span> {workflow.input.dtProjectVersion || workflow.input.dt_project_version}
                  </div>
                )}
              </div>
            </CardContent>
          </Card>
        )}

        <div className="grid md:grid-cols-3 gap-4">
          <Card>
            <CardHeader className="pb-2"><CardTitle className="text-sm">Repository</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              {(() => {
                // Get repository URL with fallback priority: repositoryUrl > input.repositoryUrl > input.repository
                let repoUrl = workflow.repositoryUrl;
                if (!repoUrl || repoUrl === 'unknown' || repoUrl === '-') {
                  repoUrl = workflow.input?.repositoryUrl || workflow.input?.repository || null;
                }
                
                // Get branch with fallback priority: branchName > input.branch
                let branch = workflow.branchName;
                if (!branch || branch === 'unknown' || branch === '-') {
                  branch = workflow.input?.branch || null;
                }
                
                // Get commit ID with fallback priority: gitCommitId > input.commitId > input.commit_id
                let commitId = workflow.gitCommitId;
                if (!commitId || commitId === 'unknown' || commitId === '-') {
                  commitId = workflow.input?.commitId || workflow.input?.commit_id || null;
                }
                
                return (
                  <>
                    {repoUrl && repoUrl !== 'unknown' && repoUrl !== '-' ? (
                      <a href={repoUrl} target="_blank" className="text-primary flex items-center gap-1 text-sm hover:underline">
                        {repoUrl} <ExternalLink className="h-3 w-3" />
                      </a>
                    ) : (
                      <span className="text-sm text-muted-foreground">-</span>
                    )}
                    <div className="flex items-center gap-2 text-sm">
                      <GitBranch className="h-4 w-4" /> {branch || '-'}
                    </div>
                    <div className="flex items-center gap-2 text-sm font-mono">
                      <GitCommit className="h-4 w-4" /> {commitId || '-'}
                    </div>
                  </>
                );
              })()}
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="pb-2"><CardTitle className="text-sm">Scan Info</CardTitle></CardHeader>
            <CardContent className="space-y-2 text-sm">
              <div><span className="text-muted-foreground">Type:</span> {workflow.scanType}</div>
              <div><span className="text-muted-foreground">Tool:</span> {workflow.scanningTool}</div>
              <div><span className="text-muted-foreground">CSI:</span> {workflow.csi}</div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="pb-2"><CardTitle className="text-sm">Timeline</CardTitle></CardHeader>
            <CardContent className="space-y-2 text-sm">
              <div className="flex items-center gap-2"><Clock className="h-4 w-4" /> Created: {formatDate(workflow.createdAt)}</div>
              <div className="flex items-center gap-2"><Clock className="h-4 w-4" /> Started: {formatDate(workflow.startedAt)}</div>
              {workflow.completedAt && <div className="flex items-center gap-2"><CheckCircle className="h-4 w-4 text-green-500" /> Completed: {formatDate(workflow.completedAt)}</div>}
            </CardContent>
          </Card>
        </div>

        {workflow.exception && (
          <ExceptionCard exception={workflow.exception} />
        )}

        <Card>
          <CardHeader><CardTitle>Activity Timeline</CardTitle></CardHeader>
          <CardContent><GanttChart activities={workflow.activities} /></CardContent>
        </Card>
      </main>
    </div>
  );
}
