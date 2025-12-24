/**
 * Application Configuration
 * All configurable options are centralized here for easy customization
 */

export const appConfig = {
  // API Configuration
  api: {
    baseUrl: import.meta.env.VITE_API_BASE_URL || '/api',
    timeout: 30000,
  },

  // Polling Configuration
  polling: {
    enabled: true,
    intervalMs: 10000, // 10 seconds default
  },

  // Pagination Configuration
  pagination: {
    defaultPageSize: 25,
    pageSizeOptions: [10, 25, 50, 100],
  },

  // Date/Time Format Configuration
  dateFormat: {
    display: 'MMM dd, yyyy HH:mm:ss', // e.g., "Jan 15, 2024 14:30:00"
    short: 'MMM dd, yyyy',
    time: 'HH:mm:ss',
    iso: "yyyy-MM-dd'T'HH:mm:ss.SSSxxx",
  },

  // Workflow Status Configuration
  workflowStatuses: [
    { value: 'QUEUED', label: 'Queued', color: 'bg-slate-500' },
    { value: 'RUNNING', label: 'Running', color: 'bg-blue-500' },
    { value: 'COMPLETED', label: 'Completed', color: 'bg-green-500' },
    { value: 'FAILED', label: 'Failed', color: 'bg-red-500' },
    { value: 'CANCELLED', label: 'Cancelled', color: 'bg-orange-500' },
    { value: 'TIMED_OUT', label: 'Timed Out', color: 'bg-yellow-500' },
  ] as const,

  // Activity Configuration
  activityFields: [
    { key: 'name', label: 'Activity Name', visible: true },
    { key: 'status', label: 'Status', visible: true },
    { key: 'startTime', label: 'Start Time', visible: true },
    { key: 'endTime', label: 'End Time', visible: true },
    { key: 'duration', label: 'Duration', visible: true },
    { key: 'retryCount', label: 'Retry Count', visible: true },
    { key: 'error', label: 'Error', visible: true },
  ],

  // Authorization Configuration
  auth: {
    // Groups that have access to ALL CSIs
    adminGroups: ['appsec-admins', 'platform-admins', 'security-admins'],
    
    // Pattern for CSI-specific group access
    // {CSI} will be replaced with the actual CSI ID
    csiGroupPattern: '{CSI}-appsec-workflows',
    
    // OIDC Configuration (for PingFederate)
    oidc: {
      authority: import.meta.env.VITE_OIDC_AUTHORITY || 'https://your-pingfederate-server.com',
      clientId: import.meta.env.VITE_OIDC_CLIENT_ID || 'workflow-ui-client',
      redirectUri: import.meta.env.VITE_OIDC_REDIRECT_URI || window.location.origin + '/auth/callback',
      scope: 'openid profile email groups',
    },
  },

  // Temporal Configuration
  temporal: {
    uiUrl: import.meta.env.VITE_TEMPORAL_UI_URL || 'http://localhost:8080',
    namespace: import.meta.env.VITE_TEMPORAL_NAMESPACE || 'default',
  },

  // Theme Configuration
  theme: {
    cookieName: 'workflow-ui-theme',
    cookieMaxAge: 365 * 24 * 60 * 60, // 1 year in seconds
    default: 'system' as 'light' | 'dark' | 'system',
  },

  // Workflow Table Columns Configuration
  workflowColumns: [
    { key: 'workflowId', label: 'Workflow ID', visible: true, sortable: true },
    { key: 'csi', label: 'CSI', visible: true, sortable: true, filterable: true },
    { key: 'componentName', label: 'Component', visible: true, sortable: true, filterable: true },
    { key: 'buildId', label: 'Build ID', visible: true, sortable: true, filterable: true },
    { key: 'scanningTool', label: 'Scanning Tool', visible: true, sortable: true, filterable: true },
    { key: 'repositoryUrl', label: 'Repository', visible: true, sortable: false },
    { key: 'branchName', label: 'Branch', visible: true, sortable: true },
    { key: 'scanType', label: 'Scan Type', visible: true, sortable: true },
    { key: 'gitCommitId', label: 'Commit', visible: true, sortable: false },
    { key: 'status', label: 'Status', visible: true, sortable: true },
    { key: 'requestId', label: 'Request ID', visible: false, sortable: false },
    { key: 'createdAt', label: 'Created', visible: true, sortable: true },
  ],

  // Exception Display Configuration
  exception: {
    defaultVisibleLines: 4, // Number of lines to show when collapsed
  },
} as const;

export type WorkflowStatus = typeof appConfig.workflowStatuses[number]['value'];
export type ThemeMode = 'light' | 'dark' | 'system';
