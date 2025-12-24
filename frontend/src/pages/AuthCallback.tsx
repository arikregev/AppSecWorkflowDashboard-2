import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Activity, AlertCircle, CheckCircle } from 'lucide-react';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { appConfig } from '@/config/app.config';

type CallbackStatus = 'processing' | 'success' | 'error';

interface TokenResponse {
  access_token: string;
  id_token: string;
  refresh_token?: string;
  expires_in: number;
  token_type: string;
}

interface UserInfo {
  sub: string;
  email: string;
  name: string;
  groups: string[];
}

export default function AuthCallback() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const [status, setStatus] = useState<CallbackStatus>('processing');
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const handleCallback = async () => {
      const code = searchParams.get('code');
      const state = searchParams.get('state');
      const errorParam = searchParams.get('error');
      const errorDescription = searchParams.get('error_description');

      // Handle error from OIDC provider
      if (errorParam) {
        setStatus('error');
        setError(errorDescription || `Authentication failed: ${errorParam}`);
        return;
      }

      // Validate authorization code
      if (!code) {
        setStatus('error');
        setError('No authorization code received from identity provider');
        return;
      }

      try {
        // In production, exchange the authorization code for tokens
        // This should be done via your backend to keep client_secret secure
        const tokens = await exchangeCodeForTokens(code);
        
        // Get user info from the tokens or userinfo endpoint
        const userInfo = await getUserInfo(tokens.access_token);
        
        // Store authentication data
        const authData = {
          user: {
            id: userInfo.sub,
            email: userInfo.email,
            name: userInfo.name,
            groups: userInfo.groups,
          },
          accessToken: tokens.access_token,
          refreshToken: tokens.refresh_token,
          expiresAt: Date.now() + tokens.expires_in * 1000,
        };
        
        localStorage.setItem('workflow_auth', JSON.stringify(authData));
        
        setStatus('success');
        
        // Redirect to original destination or home
        const returnTo = state ? decodeURIComponent(state) : '/';
        setTimeout(() => navigate(returnTo, { replace: true }), 1000);
        
      } catch (err) {
        setStatus('error');
        setError(err instanceof Error ? err.message : 'Failed to complete authentication');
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
                <p>Exchanging authorization code...</p>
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
                <p><strong>Provider:</strong> PingFederate OIDC</p>
                <p><strong>Authority:</strong> {appConfig.auth.oidc.authority}</p>
                <p><strong>Callback URL:</strong> {appConfig.auth.oidc.redirectUri}</p>
                <p><strong>Status:</strong> {status}</p>
                {searchParams.get('code') && (
                  <p><strong>Code:</strong> {searchParams.get('code')?.slice(0, 20)}...</p>
                )}
              </div>
            </details>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}

/**
 * Exchange authorization code for tokens
 * 
 * IMPORTANT: In production, this should be done via your backend API
 * to keep the client_secret secure. The backend would:
 * 1. Receive the authorization code
 * 2. Exchange it with PingFederate using client_id + client_secret
 * 3. Return the tokens to the frontend
 */
async function exchangeCodeForTokens(code: string): Promise<TokenResponse> {
  const { authority, clientId, redirectUri } = appConfig.auth.oidc;
  
  // In production, call your backend API instead:
  // const response = await fetch('/api/auth/token', {
  //   method: 'POST',
  //   headers: { 'Content-Type': 'application/json' },
  //   body: JSON.stringify({ code }),
  // });
  
  console.log('Token exchange would be performed with:', {
    tokenEndpoint: `${authority}/token`,
    clientId,
    redirectUri,
    code: code.slice(0, 20) + '...',
  });
  
  // Mock response for development
  await new Promise(resolve => setTimeout(resolve, 1000));
  
  return {
    access_token: 'mock-access-token-' + Date.now(),
    id_token: 'mock-id-token-' + Date.now(),
    refresh_token: 'mock-refresh-token-' + Date.now(),
    expires_in: 3600,
    token_type: 'Bearer',
  };
}

/**
 * Get user info from the access token
 * 
 * This can be done by:
 * 1. Decoding the ID token (JWT) on the frontend
 * 2. Calling the userinfo endpoint with the access token
 * 3. Having your backend return user info after token exchange
 */
async function getUserInfo(accessToken: string): Promise<UserInfo> {
  const { authority } = appConfig.auth.oidc;
  
  // In production, either decode the ID token or call userinfo endpoint:
  // const response = await fetch(`${authority}/userinfo`, {
  //   headers: { Authorization: `Bearer ${accessToken}` },
  // });
  // return response.json();
  
  console.log('User info would be fetched from:', `${authority}/userinfo`);
  
  // Mock response for development - matches the mock user in AuthContext
  await new Promise(resolve => setTimeout(resolve, 500));
  
  return {
    sub: 'user-001',
    email: 'developer@company.com',
    name: 'Dev User',
    groups: ['appsec-admins', '123456-appsec-workflows', '789012-appsec-workflows'],
  };
}
