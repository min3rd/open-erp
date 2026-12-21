import { Injectable, inject } from '@angular/core';
import { Observable, forkJoin, map, of, catchError } from 'rxjs';
import { ApiService } from '@shared';
import { buildQuery } from '@shared';
import {
  ApiResponse,
  Branch,
  BranchAssignment,
  DepartmentNode,
  ListData,
  Membership,
  ResponseKey,
  TenantUser
} from '@shared';
import { AuthService } from './auth.service';

export interface BranchPayload {
  code: string;
  name: string;
  phone?: string;
  address?: string;
}

export interface DepartmentPayload {
  code: string;
  name: string;
  branch_id?: string | null;
  parent_id?: string | null;
  manager_user_id?: string | null;
}

export interface MembershipPayload {
  user_id: string;
  branch_id: string;
  department_id: string;
  direct_manager_user_id?: string | null;
  title?: string;
  is_primary?: boolean;
}

export interface BranchAssignmentPayload {
  user_id: string;
  branch_id: string;
  is_primary: boolean;
  can_manage: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class OrganizationService {
  private api = inject(ApiService);
  private auth = inject(AuthService);

  getBranches(): Observable<ApiResponse<ListData<Branch>>> {
    return this.api.get<ListData<Branch>>('/api/v1/org/branches');
  }

  createBranch(payload: BranchPayload): Observable<ApiResponse<Branch>> {
    return this.api.post<Branch>('/api/v1/org/branches', {
      [ResponseKey.CODE]: payload.code,
      [ResponseKey.NAME]: payload.name,
      [ResponseKey.PHONE]: payload.phone || null,
      [ResponseKey.ADDRESS]: payload.address || null
    });
  }

  updateBranch(branchId: string, payload: BranchPayload): Observable<ApiResponse<Branch>> {
    return this.api.put<Branch>(`/api/v1/org/branches/${branchId}`, {
      [ResponseKey.CODE]: payload.code,
      [ResponseKey.NAME]: payload.name,
      [ResponseKey.PHONE]: payload.phone || null,
      [ResponseKey.ADDRESS]: payload.address || null
    });
  }

  deleteBranch(branchId: string): Observable<ApiResponse<null>> {
    return this.api.delete<null>(`/api/v1/org/branches/${branchId}`);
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

  createDepartment(payload: DepartmentPayload): Observable<ApiResponse<DepartmentNode>> {
    return this.api.post<DepartmentNode>('/api/v1/org/departments', {
      [ResponseKey.CODE]: payload.code,
      [ResponseKey.NAME]: payload.name,
      [ResponseKey.BRANCH_ID]: payload.branch_id || null,
      [ResponseKey.PARENT_ID]: payload.parent_id || null,
      [ResponseKey.MANAGER_USER_ID]: payload.manager_user_id || null
    });
  }

  updateDepartment(departmentId: string, payload: DepartmentPayload): Observable<ApiResponse<DepartmentNode>> {
    return this.api.put<DepartmentNode>(`/api/v1/org/departments/${departmentId}`, {
      [ResponseKey.CODE]: payload.code,
      [ResponseKey.NAME]: payload.name,
      [ResponseKey.BRANCH_ID]: payload.branch_id || null,
      [ResponseKey.PARENT_ID]: payload.parent_id || null,
      [ResponseKey.MANAGER_USER_ID]: payload.manager_user_id || null
    });
  }

  deleteDepartment(departmentId: string): Observable<ApiResponse<null>> {
    return this.api.delete<null>(`/api/v1/org/departments/${departmentId}`);
  }

  moveDepartment(departmentId: string, newParentId: string | null): Observable<ApiResponse<DepartmentNode>> {
    return this.api.put<DepartmentNode>(`/api/v1/org/departments/${departmentId}/move`, {
      [ResponseKey.NEW_PARENT_ID]: newParentId || null
    });
  }

  getMemberships(query?: { user_id?: string; branch_id?: string; department_id?: string }): Observable<ApiResponse<ListData<Membership>>> {
    const params: Record<string, string | undefined> = {
      ...(query ?? {}),
      all: query?.user_id ? undefined : 'true'
    };
    const memberships$ = this.api.get<ListData<Membership>>(`/api/v1/org/memberships${buildQuery(params)}`);
    const users$ = this.auth.hasPermission('core:user:read') === false
      ? of<ApiResponse<ListData<TenantUser>> | null>(null)
      : this.api.get<ListData<TenantUser>>('/api/v1/iam/users?page=0&size=200')
          .pipe(catchError(() => of<ApiResponse<ListData<TenantUser>> | null>(null)));
    return forkJoin({ memberships: memberships$, users: users$ }).pipe(
      map(({ memberships, users }) => {
        const userById = new Map(
          (users?.data?.items ?? []).map((user) => [user.user_id ?? user.id, user])
        );
        const items = (memberships.data?.items ?? [])
          .filter((item) => !query?.branch_id || item.branch_id === query.branch_id)
          .filter((item) => !query?.department_id || item.department_id === query.department_id)
          .map((item) => {
            const user = userById.get(item.user_id);
            return {
              ...item,
              user_email: item.user_email ?? user?.email ?? null,
              user_full_name: item.user_full_name ?? user?.full_name ?? null
            };
          });
        return {
          ...memberships,
          data: { ...(memberships.data ?? { items: [] }), items }
        };
      })
    );
  }

  createMembership(payload: MembershipPayload): Observable<ApiResponse<Membership>> {
    return this.api.post<Membership>('/api/v1/org/memberships', {
      [ResponseKey.USER_ID]: payload.user_id,
      [ResponseKey.BRANCH_ID]: payload.branch_id,
      [ResponseKey.DEPARTMENT_ID]: payload.department_id,
      [ResponseKey.DIRECT_MANAGER_USER_ID]: payload.direct_manager_user_id || null,
      [ResponseKey.TITLE]: payload.title || null,
      [ResponseKey.IS_PRIMARY]: payload.is_primary ?? true
    });
  }

  updateMembership(membershipId: string, payload: MembershipPayload): Observable<ApiResponse<Membership>> {
    return this.api.put<Membership>(`/api/v1/org/memberships/${membershipId}`, {
      [ResponseKey.USER_ID]: payload.user_id,
      [ResponseKey.BRANCH_ID]: payload.branch_id,
      [ResponseKey.DEPARTMENT_ID]: payload.department_id,
      [ResponseKey.DIRECT_MANAGER_USER_ID]: payload.direct_manager_user_id || null,
      [ResponseKey.TITLE]: payload.title || null,
      [ResponseKey.IS_PRIMARY]: payload.is_primary ?? true
    });
  }

  deleteMembership(membershipId: string): Observable<ApiResponse<null>> {
    return this.api.delete<null>(`/api/v1/org/memberships/${membershipId}`);
  }

  getBranchAssignments(query?: { user_id?: string; branch_id?: string }): Observable<ApiResponse<ListData<BranchAssignment>>> {
    return this.api.get<ListData<BranchAssignment>>(`/api/v1/org/branch-access${buildQuery({ ...(query ?? {}), all: query?.user_id ? undefined : 'true' })}`);
  }

  createBranchAssignment(payload: BranchAssignmentPayload): Observable<ApiResponse<BranchAssignment>> {
    return this.api.post<BranchAssignment>('/api/v1/org/branch-access', {
      [ResponseKey.USER_ID]: payload.user_id,
      [ResponseKey.BRANCH_ID]: payload.branch_id,
      [ResponseKey.IS_PRIMARY]: payload.is_primary,
      [ResponseKey.CAN_MANAGE]: payload.can_manage
    });
  }

  updateBranchAssignment(assignmentId: string, payload: Partial<BranchAssignmentPayload>): Observable<ApiResponse<BranchAssignment>> {
    return this.api.put<BranchAssignment>(`/api/v1/org/branch-access/${assignmentId}`, {
      [ResponseKey.IS_PRIMARY]: payload.is_primary,
      [ResponseKey.CAN_MANAGE]: payload.can_manage
    });
  }

  deleteBranchAssignment(assignmentId: string): Observable<ApiResponse<null>> {
    return this.api.delete<null>(`/api/v1/org/branch-access/${assignmentId}`);
  }
}
