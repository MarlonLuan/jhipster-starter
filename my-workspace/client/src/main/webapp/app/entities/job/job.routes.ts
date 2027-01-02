import { Routes } from '@angular/router';

import { userRouteAccessService } from 'app/core/auth';

import JobResolve from './route/job-routing-resolve.service';

const jobRoute: Routes = [
  {
    path: '',
    loadComponent: () => import('./list/job').then(m => m.Job),
    data: {
      authorities: ['ROLE_USER'],
    },
    canActivate: [userRouteAccessService],
  },
  {
    path: ':id/view',
    loadComponent: () => import('./detail/job-detail').then(m => m.JobDetail),
    resolve: {
      job: JobResolve,
    },
    data: {
      authorities: ['ROLE_USER'],
    },
    canActivate: [userRouteAccessService],
  },
  {
    path: 'new',
    loadComponent: () => import('./update/job-update').then(m => m.JobUpdate),
    resolve: {
      job: JobResolve,
    },
    data: {
      authorities: ['ROLE_USER'],
    },
    canActivate: [userRouteAccessService],
  },
  {
    path: ':id/edit',
    loadComponent: () => import('./update/job-update').then(m => m.JobUpdate),
    resolve: {
      job: JobResolve,
    },
    data: {
      authorities: ['ROLE_USER'],
    },
    canActivate: [userRouteAccessService],
  },
];

export default jobRoute;
