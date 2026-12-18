import { useQuery } from '@tanstack/react-query';
import { getJson } from '../../shared/api/http';

/** Same fields as the backend record SystemStatus.java. */
export interface SystemStatus {
  database: string;
  schemaVersion: string;
  topicCount: number;
  serverTime: string;
}

export function useSystemStatus() {
  return useQuery({
    queryKey: ['system-status'],
    queryFn: () => getJson<SystemStatus>('/api/system/status'),
  });
}
