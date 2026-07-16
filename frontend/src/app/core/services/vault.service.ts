import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { VaultEntry, VaultEntryRequest } from '../models/vault.model';

@Injectable({ providedIn: 'root' })
export class VaultService {
  private readonly apiUrl = '/api/vault';

  constructor(private http: HttpClient) {}

  list(): Observable<VaultEntry[]> {
    return this.http.get<VaultEntry[]>(this.apiUrl);
  }

  create(request: VaultEntryRequest): Observable<VaultEntry> {
    return this.http.post<VaultEntry>(this.apiUrl, request);
  }

  update(id: string, request: VaultEntryRequest): Observable<VaultEntry> {
    return this.http.put<VaultEntry>(`${this.apiUrl}/${id}`, request);
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
