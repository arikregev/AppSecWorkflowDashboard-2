import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Activity, AlertCircle, CheckCircle } from 'lucide-react';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { appConfig } from '@/config/app.config';

type CallbackStatus = 'processing' | 'success' | 'error';

export default function AuthCallback() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const [status, setStatus] = useState<CallbackStatus>('processing');
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const handleCallback = async () => {
      const success = searchParams.get('success');
      const errorParam = searchParams.get('error');
      const errorDescription = searchParams.get('error_description');
      const state = searchParams.get('state');

      // Handle error from backend/OIDC provider
      if (errorParam) {
        setStatus('error');
        setError(errorDescription || `Authentication failed: ${errorParam}`);
        return;
      }

      // Check if authentication was successful
      if (success === 'true') {
        try {
          // Backend has handled the OIDC flow and set session cookie
          // Now fetch user info from backend
          const apiBaseUrl = appConfig.api.baseUrl;
          const response = await fetch(`${apiBaseUrl}/auth/user`, {
            method: 'GET',
            credentials: 'include', // Include session cookies
            headers: {
              'Content-Type': 'application/json',
            },
          });

          if (response.ok) {
            const userData = await response.json();
            
            // Store user info in localStorage
            localStorage.setItem('workflow_auth', JSON.stringify({ user: userData }));
            
            setStatus('success');
            
            // Redirect to original destination or home
            const returnTo = state ? decodeURIComponent(state) : '/';
            setTimeout(() => navigate(returnTo, { replace: true }), 1000);
          } else {
            throw new Error('Failed to get user information');
          }
        } catch (err) {
          setStatus('error');
          setError(err instanceof Error ? err.message : 'Failed to complete authentication');
        }
      } else {
        // No success parameter - might be direct callback from OIDC provider
        // This shouldn't happen in the new flow, but handle gracefully
        setStatus('error');
        setError('Invalid callback - authentication flow may have been interrupted');
      }
    };

    handleCallback();
  }, [searchParams, navigate]);

  const handleRetry = () => {
    navigate('/login', { replace: true });
  };

  return (
    <div className="min-h-screen bg-background flex items-center justify-center p-4">
      <Card className="w-full max-w-md border-border/50">
        <CardHeader className="text-center">
          <div className="mx-auto h-12 w-12 rounded-xl bg-primary flex items-center justify-center mb-4">
            <Activity className="h-6 w-6 text-primary-foreground" />
          </div>
          <CardTitle>
            {status === 'processing' && 'Completing Sign In'}
            {status === 'success' && 'Sign In Successful'}
            {status === 'error' && 'Authentication Failed'}
          </CardTitle>
          <CardDescription>
            {status === 'processing' && 'Please wait while we verify your credentials...'}
            {status === 'success' && 'Redirecting you to the dashboard...'}
            {status === 'error' && 'There was a problem signing you in'}
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          {status === 'processing' && (
            <div className="flex flex-col items-center gap-4">
              <div className="h-8 w-8 border-4 border-primary border-t-transparent rounded-full animate-spin" />
              <div className="text-sm text-muted-foreground space-y-1 text-center">
                <p>Completing authentication...</p>
                <p className="text-xs">This may take a few seconds</p>
              </div>
            </div>
          )}

          {status === 'success' && (
            <div className="flex flex-col items-center gap-4">
              <div className="h-12 w-12 rounded-full bg-green-500/10 flex items-center justify-center">
                <CheckCircle className="h-6 w-6 text-green-500" />
              </div>
              <p className="text-sm text-muted-foreground">
                You will be redirected automatically
              </p>
            </div>
          )}

          {status === 'error' && (
            <div className="space-y-4">
              <div className="flex items-start gap-3 p-3 rounded-md bg-destructive/10">
                <AlertCircle className="h-5 w-5 text-destructive mt-0.5" />
                <div className="text-sm">
                  <p className="font-medium text-destructive">Error Details</p>
                  <p className="text-muted-foreground">{error}</p>
                </div>
              </div>
              <Button onClick={handleRetry} className="w-full">
                Try Again
              </Button>
            </div>
          )}

          <div className="pt-4 border-t border-border/50">
            <details className="text-xs text-muted-foreground">
              <summary className="cursor-pointer font-medium text-foreground mb-2">
                Technical Details
              </summary>
              <div className="space-y-1 pl-2 border-l-2 border-border">
                <p><strong>Provider:</strong> PingFederate OIDC (via Backend)</p>
                <p><strong>Status:</strong> {status}</p>
                {searchParams.get('success') && (
                  <p><strong>Success:</strong> {searchParams.get('success')}</p>
                )}
                {searchParams.get('error') && (
                  <p><strong>Error:</strong> {searchParams.get('error')}</p>
                )}
              </div>
            </details>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}

