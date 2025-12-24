import { Shield, ShieldCheck } from 'lucide-react';
import { Badge } from '@/components/ui/badge';
import {
  Tooltip,
  TooltipContent,
  TooltipTrigger,
} from '@/components/ui/tooltip';
import { useAuth } from '@/contexts/AuthContext';

export function AccessBadge() {
  const { hasAdminAccess, getAccessibleCSIs } = useAuth();
  const isAdmin = hasAdminAccess();
  const accessibleCSIs = getAccessibleCSIs();

  if (isAdmin) {
    return (
      <Tooltip>
        <TooltipTrigger asChild>
          <Badge variant="default" className="gap-1 cursor-help">
            <ShieldCheck className="h-3 w-3" />
            Admin
          </Badge>
        </TooltipTrigger>
        <TooltipContent>
          <p className="font-medium">Full Access</p>
          <p className="text-xs text-muted-foreground">
            You have access to all CSIs and workflows
          </p>
        </TooltipContent>
      </Tooltip>
    );
  }

  const csiCount = Array.isArray(accessibleCSIs) ? accessibleCSIs.length : 0;

  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <Badge variant="secondary" className="gap-1 cursor-help">
          <Shield className="h-3 w-3" />
          Limited ({csiCount} CSI{csiCount !== 1 ? 's' : ''})
        </Badge>
      </TooltipTrigger>
      <TooltipContent>
        <p className="font-medium">Limited Access</p>
        <p className="text-xs text-muted-foreground">
          You can view workflows for: {Array.isArray(accessibleCSIs) ? accessibleCSIs.join(', ') : 'none'}
        </p>
      </TooltipContent>
    </Tooltip>
  );
}
