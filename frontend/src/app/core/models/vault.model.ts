export interface VaultEntry {
  id: string;
  siteName: string;
  siteUrl: string | null;
  username: string;
  password: string;
  notes: string | null;
  updatedAt: string;
}

export interface VaultEntryRequest {
  siteName: string;
  siteUrl?: string;
  username: string;
  password: string;
  notes?: string;
}
