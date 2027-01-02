import { Component, computed, effect, inject, linkedSignal, signal, untracked } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Data, ParamMap, Router, RouterLink } from '@angular/router';

import { FontAwesomeModule } from '@fortawesome/angular-fontawesome';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap/modal';
import { NgbPagination } from '@ng-bootstrap/ng-bootstrap/pagination';
import { combineLatest, filter, map, tap } from 'rxjs';

import { DEFAULT_SORT_DATA, ITEMS_PER_PAGE, ITEM_DELETED_EVENT, PAGE_HEADER, SORT, TOTAL_COUNT_RESPONSE_HEADER } from 'app/config';
import { Alert, AlertError } from 'app/shared/alert';
import { HasAnyAuthorityDirective } from 'app/shared/auth';
import { SIZE_PARAM, parsePageParam, parseSizeParam } from 'app/shared/jhipster/pagination';
import { TranslateDirective } from 'app/shared/language';
import { ItemCount } from 'app/shared/pagination';
import { SortByDirective, SortDirective, SortService, type SortState, sortStateSignal } from 'app/shared/sort';
import { LocationDeleteDialog } from '../delete/location-delete-dialog';
import { ILocation } from '../location.model';
import { LocationService } from '../service/location.service';

@Component({
  selector: 'jhi-location',
  templateUrl: './location.html',
  imports: [
    RouterLink,
    FontAwesomeModule,
    HasAnyAuthorityDirective,
    AlertError,
    Alert,
    SortDirective,
    SortByDirective,
    TranslateDirective,
    NgbPagination,
    ItemCount,
  ],
})
export class Location {
  readonly locations = linkedSignal(() => this.fillComponentAttributesFromResponseBody([...this.locationService.locations()]));

  sortState = sortStateSignal({});

  readonly itemsPerPage = signal(ITEMS_PER_PAGE);
  readonly totalItems = computed(() => Number(this.locationService.locationsResource.headers()?.get(TOTAL_COUNT_RESPONSE_HEADER) ?? 0));
  readonly page = signal(1);

  readonly router = inject(Router);
  private readonly locationService = inject(LocationService);
  // eslint-disable-next-line @typescript-eslint/member-ordering
  readonly isLoading = this.locationService.locationsResource.isLoading;
  /** The server gave the list, and did not refuse it: without entities, there are none. */
  // eslint-disable-next-line @typescript-eslint/member-ordering
  readonly isLoaded = computed(() => this.locationService.locationsResource.hasValue());
  private readonly activatedRoute = inject(ActivatedRoute);
  private readonly activatedRouteState = toSignal(
    combineLatest([this.activatedRoute.queryParamMap, this.activatedRoute.data]).pipe(
      map(([queryParamMap, data]) => ({ queryParamMap, data })),
    ),
    { initialValue: { queryParamMap: this.activatedRoute.snapshot.queryParamMap, data: this.activatedRoute.snapshot.data } },
  );
  private readonly sortService = inject(SortService);
  private readonly modalService = inject(NgbModal);

  constructor() {
    effect(() => {
      const activatedRouteState = this.activatedRouteState();
      untracked(() => {
        // Only watch for route changes. Other signals should be ignored.
        this.fillComponentAttributeFromRoute(activatedRouteState.queryParamMap, activatedRouteState.data);
        this.load();
      });
    });
  }

  trackId = (item: ILocation): string => this.locationService.getLocationIdentifier(item);

  delete(location: ILocation): void {
    const modalRef = this.modalService.open(LocationDeleteDialog, { size: 'lg', backdrop: 'static' });
    modalRef.componentInstance.location = location;
    // unsubscribe not needed because closed completes on modal close
    modalRef.closed
      .pipe(
        filter(reason => reason === ITEM_DELETED_EVENT),
        tap(() => this.load()),
      )
      .subscribe();
  }

  load(): void {
    this.queryBackend();
  }

  navigateToWithComponentValues(event: SortState): void {
    // A new sort shows its first page.
    this.handleNavigation(1, event);
  }

  navigateToPage(page: number): void {
    this.handleNavigation(page, this.sortState());
  }

  private fillComponentAttributeFromRoute(params: ParamMap, data: Data): void {
    this.page.set(parsePageParam(params.get(PAGE_HEADER)));
    this.itemsPerPage.set(parseSizeParam(params.get(SIZE_PARAM)));
    this.sortState.set(this.sortService.parseSortParam(params.get(SORT) ?? data[DEFAULT_SORT_DATA]));
  }

  private fillComponentAttributesFromResponseBody(data: ILocation[]): ILocation[] {
    return data;
  }

  private queryBackend(): void {
    const pageToLoad: number = this.page();
    const queryObject: any = {
      page: pageToLoad - 1,
      size: this.itemsPerPage(),
      sort: this.sortService.buildSortParam(this.sortState()),
    };
    this.locationService.locationsParams.set(queryObject);
  }

  private handleNavigation(page: number, sortState: SortState): void {
    const queryParamsObj = {
      page,
      size: this.itemsPerPage(),
      sort: this.sortService.buildSortParam(sortState),
    };

    void this.router.navigate(['./'], {
      relativeTo: this.activatedRoute,
      queryParams: queryParamsObj,
    });
  }
}
