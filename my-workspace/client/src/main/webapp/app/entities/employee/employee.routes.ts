import { Routes } from '@angular/router';

import { userRouteAccessService } from 'app/core/auth';

import EmployeeResolve from './route/employee-routing-resolve.service';

const employeeRoute: Routes = [
  {
    path: '',
    loadComponent: () => import('./list/employee').then(m => m.Employee),
    data: {
      authorities: ['ROLE_USER'],
    },
    canActivate: [userRouteAccessService],
  },
  {
    path: ':id/view',
    loadComponent: () => import('./detail/employee-detail').then(m => m.EmployeeDetail),
    resolve: {
      employee: EmployeeResolve,
    },
    data: {
      authorities: ['ROLE_USER'],
    },
    canActivate: [userRouteAccessService],
  },
  {
    path: 'new',
    loadComponent: () => import('./update/employee-update').then(m => m.EmployeeUpdate),
    resolve: {
      employee: EmployeeResolve,
    },
    data: {
      authorities: ['ROLE_USER'],
    },
    canActivate: [userRouteAccessService],
  },
  {
    path: ':id/edit',
    loadComponent: () => import('./update/employee-update').then(m => m.EmployeeUpdate),
    resolve: {
      employee: EmployeeResolve,
    },
    data: {
      authorities: ['ROLE_USER'],
    },
    canActivate: [userRouteAccessService],
  },
];

export default employeeRoute;
