import { useNavigate } from 'react-router-dom';
import { format } from 'date-fns';
import { ExternalLink, GitBranch, GitCommit, Workflow as WorkflowIcon } from 'lucide-react';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/ui/skeleton';
import {
  Tooltip,
  TooltipContent,
  TooltipProvider,
  TooltipTrigger,
} from '@/components/ui/tooltip';
import { StatusBadge } from '@/components/StatusBadge';
import { appConfig } from '@/config/app.config';
import { useAuth } from '@/contexts/AuthContext';
import type { Workflow } from '@/types/workflow';

interface WorkflowTableProps {
  workflows: Workflow[];
  isLoading: boolean;
}

export function WorkflowTable({ workflows, isLoading }: WorkflowTableProps) {
  const navigate = useNavigate();
  const { hasAdminAccess } = useAuth();
  const isAdmin = hasAdminAccess();

  const handleRowClick = (workflow: Workflow) => {
    navigate(`/workflow/${workflow.id}`);
  };

  const formatDate = (dateString: string) => {
    try {
      return format(new Date(dateString), appConfig.dateFormat.display);
    } catch {
      return dateString;
    }
  };

  const truncateCommit = (commit: string | null | undefined) => {
    if (!commit) return '-';
    // Show last 8 characters instead of first 8
    return commit.length > 8 ? commit.slice(-8) : commit;
  };

  const truncateRunId = (runId: string | null | undefined) => {
    if (!runId) return '-';
    // Show last 8 characters instead of first 8
    return runId.length > 8 ? runId.slice(-8) : runId;
  };

  if (isLoading) {
    return (
      <div className="rounded-lg border bg-card">
        <Table>
          <TableHeader>
            <TableRow className="bg-muted/50">
              <TableHead>Workflow ID</TableHead>
              <TableHead>Run ID</TableHead>
              <TableHead>CSI</TableHead>
              <TableHead>Component</TableHead>
              <TableHead>Build</TableHead>
              <TableHead>Tool</TableHead>
              <TableHead>Branch</TableHead>
              <TableHead>Commit</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Created</TableHead>
              {isAdmin && <TableHead></TableHead>}
              <TableHead></TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {Array.from({ length: 5 }).map((_, i) => (
              <TableRow key={i}>
                {Array.from({ length: isAdmin ? 12 : 11 }).map((_, j) => (
                  <TableCell key={j}>
                    <Skeleton className="h-5 w-full" />
                  </TableCell>
                ))}
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
    );
  }

  if (workflows.length === 0) {
    return (
      <div className="rounded-lg border bg-card p-12 text-center">
        <p className="text-muted-foreground">No workflows found matching your filters.</p>
      </div>
    );
  }

  return (
    <TooltipProvider>
      <div className="rounded-lg border bg-card overflow-hidden">
        <div className="overflow-x-auto scrollbar-thin">
          <Table>
            <TableHeader>
              <TableRow className="bg-muted/50 hover:bg-muted/50">
                <TableHead className="font-semibold">Workflow ID</TableHead>
                <TableHead className="font-semibold">Run ID</TableHead>
                <TableHead className="font-semibold">CSI</TableHead>
                <TableHead className="font-semibold">Component</TableHead>
                <TableHead className="font-semibold">Build</TableHead>
                <TableHead className="font-semibold">Tool</TableHead>
                <TableHead className="font-semibold">Branch</TableHead>
                <TableHead className="font-semibold">Commit</TableHead>
                <TableHead className="font-semibold">Status</TableHead>
                <TableHead className="font-semibold">Created</TableHead>
                {isAdmin && <TableHead className="font-semibold w-10"></TableHead>}
                <TableHead className="font-semibold w-10"></TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {workflows.map((workflow) => (
                <TableRow
                  key={workflow.id}
                  className="cursor-pointer transition-colors"
                  onClick={() => handleRowClick(workflow)}
                >
                  <TableCell className="font-mono text-xs max-w-[200px] truncate">
                    {workflow.workflowId}
                  </TableCell>
                  <TableCell className="font-mono text-xs">
                    {workflow.runId ? (
                      <Tooltip>
                        <TooltipTrigger asChild>
                          <span className="cursor-help">{truncateRunId(workflow.runId)}</span>
                        </TooltipTrigger>
                        <TooltipContent>
                          <p className="font-mono">{workflow.runId}</p>
                        </TooltipContent>
                      </Tooltip>
                    ) : (
                      '-'
                    )}
                  </TableCell>
                <TableCell className="font-medium">{workflow.csi}</TableCell>
                <TableCell>{workflow.componentName}</TableCell>
                <TableCell className="font-mono text-xs">{workflow.buildId}</TableCell>
                <TableCell>
                  <span className="px-2 py-1 bg-secondary rounded text-xs">
                    {workflow.scanningTool}
                  </span>
                </TableCell>
                <TableCell>
                  <div className="flex items-center gap-1">
                    <GitBranch className="h-3 w-3 text-muted-foreground" />
                    <span className="text-sm">
                      {(() => {
                        const branch = workflow.branchName || workflow.input?.branch;
                        if (!branch || branch === 'unknown' || branch === '-') return '-';
                        return branch;
                      })()}
                    </span>
                  </div>
                </TableCell>
                <TableCell>
                  <div className="flex items-center gap-1 font-mono text-xs">
                    <GitCommit className="h-3 w-3 text-muted-foreground" />
                    {(() => {
                      const commitId = workflow.gitCommitId || workflow.input?.commitId || workflow.input?.commit_id;
                      if (!commitId || commitId === 'unknown' || commitId === '-') return '-';
                      return (
                        <Tooltip>
                          <TooltipTrigger asChild>
                            <span className="cursor-help">{truncateCommit(commitId)}</span>
                          </TooltipTrigger>
                          <TooltipContent>
                            <p className="font-mono">{commitId}</p>
                          </TooltipContent>
                        </Tooltip>
                      );
                    })()}
                  </div>
                </TableCell>
                <TableCell>
                  <StatusBadge status={workflow.status} />
                </TableCell>
                <TableCell className="text-sm text-muted-foreground">
                  {formatDate(workflow.createdAt)}
                </TableCell>
                {isAdmin && (
                  <TableCell>
                    <Tooltip>
                      <TooltipTrigger asChild>
                        <Button
                          variant="ghost"
                          size="icon"
                          className="h-8 w-8"
                          onClick={(e) => {
                            e.stopPropagation();
                            if (workflow.workflowId && workflow.runId) {
                              const namespace = appConfig.temporal.namespace;
                              const workflowId = workflow.workflowId;
                              const runId = workflow.runId;
                              
                              // Temporal UI URL format: /namespaces/{namespace}/workflows/{workflowId}/{runId}/history
                              // Workflow IDs with colons (e.g., "252588:dashboard:1:CDXGen") are URL-encoded
                              // Run IDs (UUIDs) don't need encoding
                              const encodedNamespace = encodeURIComponent(namespace);
                              const encodedWorkflowId = encodeURIComponent(workflowId);
                              
                              // Construct the Temporal UI URL
                              // Format: {baseUrl}/namespaces/{namespace}/workflows/{workflowId}/{runId}/history
                              const temporalUrl = `${appConfig.temporal.uiUrl}/namespaces/${encodedNamespace}/workflows/${encodedWorkflowId}/${runId}/history`;
                              
                              window.open(temporalUrl, '_blank');
                            }
                          }}
                        >
                          <WorkflowIcon className="h-4 w-4" />
                        </Button>
                      </TooltipTrigger>
                      <TooltipContent>
                        <p>Open in Temporal UI</p>
                      </TooltipContent>
                    </Tooltip>
                  </TableCell>
                )}
                <TableCell>
                  <Tooltip>
                    <TooltipTrigger asChild>
                      <Button
                        variant="ghost"
                        size="icon"
                        className="h-8 w-8"
                        onClick={(e) => {
                          e.stopPropagation();
                          const repoUrl = workflow.repositoryUrl || workflow.input?.repositoryUrl || workflow.input?.repository;
                          if (repoUrl) {
                            window.open(repoUrl, '_blank');
                          }
                        }}
                      >
                        <ExternalLink className="h-4 w-4" />
                      </Button>
                    </TooltipTrigger>
                    <TooltipContent>
                      <p>Open repository in GitHub</p>
                    </TooltipContent>
                  </Tooltip>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
    </div>
    </TooltipProvider>
  );
}
