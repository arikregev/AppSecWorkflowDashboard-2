import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Activity, Shield, ArrowRight } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { useAuth } from '@/contexts/AuthContext';
import { appConfig } from '@/config/app.config';

export default function Login() {
  const { isAuthenticated, isLoading, login, error } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    if (isAuthenticated) {
      navigate('/', { replace: true });
    }
  }, [isAuthenticated, navigate]);

  const handleLogin = () => {
    login();
  };

  if (isLoading) {
    return (
      <div className="min-h-screen bg-background flex items-center justify-center">
        <div className="flex flex-col items-center gap-4">
          <div className="h-12 w-12 rounded-xl bg-primary flex items-center justify-center animate-pulse">
            <Activity className="h-6 w-6 text-primary-foreground" />
          </div>
          <p className="text-muted-foreground">Checking authentication...</p>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-background flex items-center justify-center p-4">
      <div className="w-full max-w-md">
        <div className="flex flex-col items-center mb-8">
          <div className="h-16 w-16 rounded-2xl bg-primary flex items-center justify-center mb-4">
            <Activity className="h-8 w-8 text-primary-foreground" />
          </div>
          <h1 className="text-2xl font-bold">Workflow Monitor</h1>
          <p className="text-muted-foreground">Temporal IO Dashboard</p>
        </div>

        <Card className="border-border/50">
          <CardHeader className="text-center">
            <CardTitle className="flex items-center justify-center gap-2">
              <Shield className="h-5 w-5" />
              Secure Login
            </CardTitle>
            <CardDescription>
              Sign in with your corporate credentials via PingFederate
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            {error && (
              <div className="p-3 rounded-md bg-destructive/10 text-destructive text-sm">
                {error}
              </div>
            )}

            <Button 
              onClick={handleLogin} 
              className="w-full gap-2"
              size="lg"
            >
              Sign in with PingFederate
              <ArrowRight className="h-4 w-4" />
            </Button>

            <div className="text-center">
              <p className="text-xs text-muted-foreground">
                You will be redirected to your corporate identity provider
              </p>
            </div>

            <div className="pt-4 border-t border-border/50">
              <div className="text-xs text-muted-foreground space-y-2">
                <p className="font-medium text-foreground">Access Requirements:</p>
                <ul className="list-disc list-inside space-y-1">
                  <li>Members of admin groups have full access</li>
                  <li>Other users can view workflows for their assigned CSI</li>
                  <li>CSI access is determined by group membership</li>
                </ul>
              </div>
            </div>

            <div className="pt-4 border-t border-border/50">
              <details className="text-xs text-muted-foreground">
                <summary className="cursor-pointer font-medium text-foreground mb-2">
                  Developer Info
                </summary>
                <div className="space-y-1 pl-2 border-l-2 border-border">
                  <p><strong>OIDC Authority:</strong> {appConfig.auth.oidc.authority}</p>
                  <p><strong>Client ID:</strong> {appConfig.auth.oidc.clientId}</p>
                  <p><strong>Admin Groups:</strong> {appConfig.auth.adminGroups.join(', ')}</p>
                  <p><strong>CSI Pattern:</strong> {appConfig.auth.csiGroupPattern}</p>
                </div>
              </details>
            </div>
          </CardContent>
        </Card>

        <p className="text-center text-xs text-muted-foreground mt-6">
          Protected by corporate OIDC authentication
        </p>
      </div>
    </div>
  );
}
