import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { ApiService } from './api.service';
import { ApiResponse, Branch, DepartmentNode, ListData, Membership } from '@shared';

@Injectable({
  providedIn: 'root'
})
export class OrganizationService {
  private api = inject(ApiService);

  getBranches(): Observable<ApiResponse<ListData<Branch>>> {
    return this.api.get<ListData<Branch>>('/api/v1/org/branches');
  }

  getDepartmentTree(): Observable<ApiResponse<ListData<DepartmentNode>>> {
    return this.api.get<ListData<DepartmentNode>>('/api/v1/org/departments').pipe(
      map((res) => {
        const nodes = new Map<string, DepartmentNode>();
        for (const item of res.data?.items ?? []) {
          nodes.set(item.id, { ...item, children: [] });
        }
        const roots: DepartmentNode[] = [];
        for (const node of nodes.values()) {
          const parent = node.parent_id ? nodes.get(node.parent_id) : null;
          if (parent) {
            parent.children.push(node);
          } else {
            roots.push(node);
          }
        }
        return {
          ...res,
          data: { ...(res.data ?? { items: [] }), items: roots }
        };
      })
    );
  }

  getMemberships(): Observable<ApiResponse<ListData<Membership>>> {
    return this.api.get<ListData<Membership>>('/api/v1/org/memberships?all=true');
  }
}
