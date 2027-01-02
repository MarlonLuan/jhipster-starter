import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { submit } from '@angular/forms/signals';
import { By } from '@angular/platform-browser';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';

import { FaIconLibrary } from '@fortawesome/angular-fontawesome';
import { fas } from '@fortawesome/free-solid-svg-icons';
import { NgbActiveModal, NgbModal } from '@ng-bootstrap/ng-bootstrap/modal';
import { provideTranslateService } from '@ngx-translate/core';
import { of } from 'rxjs';

import { Account } from 'app/core/auth/account.model';
import { AccountService } from 'app/core/auth/account.service';

import { EmployeeDeleteDialog } from './delete/employee-delete-dialog';
import { EmployeeDetail } from './detail/employee-detail';
import employeeRoute from './employee.routes';
import { sampleWithFullData } from './employee.test-samples';
import { Employee as EmployeeList } from './list/employee';
import { EmployeeFormService } from './update/employee-form.service';
import { EmployeeUpdate } from './update/employee-update';

const related = { id: '004a716c-7d58-420f-b029-f644967e1d69' };
const sample: any = {
  ...sampleWithFullData,
  id: '004a716c-7d58-420f-b029-f644967e1d69',
  manager: related,
  department: related,
};
const sampleWithoutData = { id: '17d5e87d-f0c0-4fac-b985-ff279089a9cd' };

describe('Employee screens', () => {
  let httpMock: HttpTestingController;

  // Answers the pending requests and the ones that their responses start: a loading resource keeps the application unstable.
  const flushAll = (body: unknown): void => {
    const headers = { link: '<http://localhost/api/foo?page=1&size=20>; rel="next"', 'X-Total-Count': '40' };
    TestBed.tick();
    for (let round = 0; round < 10; round++) {
      const requests = httpMock.match(() => true);
      if (requests.length === 0) {
        return;
      }
      requests.forEach(request => request.flush(body as any, { headers }));
      TestBed.tick();
    }
  };

  const clickAll = async (fixture: ComponentFixture<unknown>, selector: string): Promise<void> => {
    const elements: NodeListOf<HTMLElement> = fixture.nativeElement.querySelectorAll(selector);
    elements.forEach(element => element.click());
    flushAll([]);
    await fixture.whenStable();
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        provideHttpClientTesting(),
        provideRouter([{ path: '**', children: [] }]),
        NgbActiveModal,
        { provide: NgbModal, useValue: { open: vi.fn(() => ({ componentInstance: {}, closed: of() })) } },
        {
          provide: ActivatedRoute,
          useValue: {
            data: of({ defaultSort: 'id,asc', employee: sample }),
            queryParamMap: of(convertToParamMap({ page: '1', size: '1', sort: 'id,desc' })),
            snapshot: {
              data: { defaultSort: 'id,asc' },
              queryParams: {},
              queryParamMap: convertToParamMap({ page: '1', size: '1', sort: 'id,desc' }),
            },
          },
        },
      ],
    });
    TestBed.inject(FaIconLibrary).addIconPacks(fas);
    httpMock = TestBed.inject(HttpTestingController);
    vi.spyOn(globalThis, 'open').mockReturnValue(null);
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('should route to the screens', async () => {
    const screens = await Promise.all(employeeRoute.map(route => route.loadComponent!() as Promise<unknown>));

    expect(screens).toEqual([EmployeeList, EmployeeDetail, EmployeeUpdate, EmployeeUpdate]);
  });

  describe('list', () => {
    const render = async (entities: unknown[]): Promise<ComponentFixture<EmployeeList>> => {
      const fixture = TestBed.createComponent(EmployeeList);
      flushAll(entities);
      await fixture.whenStable();
      return fixture;
    };

    it('should show the entities', async () => {
      const fixture = await render([sample, sampleWithoutData]);

      expect(fixture.nativeElement.querySelectorAll('tbody tr')).toHaveLength(2);
    });

    it('should tell when there are no entities', async () => {
      const fixture = await render([]);

      expect(fixture.nativeElement.querySelector('#no-result')).not.toBeNull();
    });

    it('should not tell there are no entities while the list loads, nor when it is refused', async () => {
      const fixture = TestBed.createComponent(EmployeeList);
      TestBed.tick();
      expect(fixture.nativeElement.querySelector('h2')).not.toBeNull();
      expect(fixture.nativeElement.querySelector('#no-result')).toBeNull();

      httpMock.match(() => true).forEach(request => request.flush('error', { status: 500, statusText: 'Server Error' }));
      await fixture.whenStable();

      expect(fixture.componentInstance.isLoading()).toBe(false);
      expect(fixture.nativeElement.querySelector('#no-result')).toBeNull();
    });

    it('should navigate to the sort chosen', async () => {
      const fixture = await render([sample]);
      const navigate = vi.spyOn(fixture.componentInstance, 'navigateToWithComponentValues');

      fixture.debugElement.query(By.css('thead tr')).triggerEventHandler('sortStateChange', { predicate: 'other', order: 'desc' });

      expect(fixture.componentInstance.sortState()).toEqual({ predicate: 'other', order: 'desc' });
      expect(navigate).toHaveBeenCalledWith({ predicate: 'other', order: 'desc' });
    });

    it('should use the default sort without a sort in the location', async () => {
      Object.assign(TestBed.inject(ActivatedRoute), { queryParamMap: of(convertToParamMap({})) });
      const fixture = await render([sample, sampleWithoutData]);

      expect(fixture.nativeElement.querySelectorAll('tbody tr')).toHaveLength(2);
    });

    it('should keep the order without a sort', async () => {
      Object.assign(TestBed.inject(ActivatedRoute), { data: of({}), queryParamMap: of(convertToParamMap({})) });
      const fixture = await render([sample, sampleWithoutData]);

      expect(fixture.nativeElement.querySelectorAll('tbody tr')).toHaveLength(2);
    });

    it('should accept the actions of the rows', async () => {
      TestBed.inject(AccountService).authenticate({ login: 'other', authorities: ['ROLE_USER'] } as Account);
      const fixture = await render([sample]);

      await clickAll(fixture, 'tbody a:not([href]), tbody button, th, h2 button');

      expect(fixture.nativeElement.querySelector('h2')).not.toBeNull();
    });

    it('should show the buttons changing the entity to the users with its authorities only', async () => {
      const fixture = await render([sample]);
      const buttons = (): number =>
        (fixture.nativeElement as HTMLElement).querySelectorAll(
          '[data-cy="entityCreateButton"], [data-cy="entityEditButton"], [data-cy="entityDeleteButton"]',
        ).length;

      TestBed.inject(AccountService).authenticate({ authorities: [] as string[] } as Account);
      await fixture.whenStable();
      expect(fixture.nativeElement.querySelector('[data-cy="entityDetailsButton"]')).not.toBeNull();
      expect(buttons()).toBe(0);

      TestBed.inject(AccountService).authenticate({ authorities: ['ROLE_USER'] } as Account);
      await fixture.whenStable();
      expect(buttons()).toBe(3);
    });
  });

  describe('detail', () => {
    const render = async (entity: unknown): Promise<ComponentFixture<EmployeeDetail>> => {
      const fixture = TestBed.createComponent(EmployeeDetail);
      fixture.componentRef.setInput('employee', entity);
      await fixture.whenStable();
      return fixture;
    };

    it('should show the entity', async () => {
      const fixture = await render(sample);

      expect(fixture.nativeElement.querySelector('[data-cy="employeeDetailsHeading"]')).not.toBeNull();
    });

    it('should show an entity without data', async () => {
      const fixture = await render(sampleWithoutData);

      expect(fixture.nativeElement.querySelector('dd')).not.toBeNull();
    });

    it('should show nothing without an entity', async () => {
      const fixture = await render(null);

      expect(fixture.nativeElement.querySelector('dd')).toBeNull();
    });

    it('should accept the actions', async () => {
      TestBed.inject(AccountService).authenticate({ login: 'other', authorities: ['ROLE_USER'] } as Account);
      const fixture = await render(sample);

      await clickAll(fixture, 'a:not([href]), button');

      expect(fixture.nativeElement.querySelector('dd')).not.toBeNull();
    });

    it('should show the buttons changing the entity to the users with its authorities only', async () => {
      const fixture = await render(sample);

      TestBed.inject(AccountService).authenticate({ authorities: [] as string[] } as Account);
      await fixture.whenStable();
      expect(fixture.nativeElement.querySelector('[data-cy="entityDetailsBackButton"]')).not.toBeNull();
      expect(fixture.nativeElement.querySelector('.btn-primary, [data-cy="entityDeleteButton"]')).toBeNull();

      TestBed.inject(AccountService).authenticate({ authorities: ['ROLE_USER'] } as Account);
      await fixture.whenStable();
      expect(fixture.nativeElement.querySelector('[data-cy="entityDeleteButton"]')).not.toBeNull();
    });
  });

  describe('update', () => {
    const render = async (): Promise<ComponentFixture<EmployeeUpdate>> => {
      const fixture = TestBed.createComponent(EmployeeUpdate);
      flushAll([related]);
      await fixture.whenStable();
      return fixture;
    };

    it('should show the form of an entity', async () => {
      const fixture = await render();

      expect(fixture.nativeElement.querySelector('#save-entity')).not.toBeNull();
    });

    it('should show the form of an entity without data', async () => {
      TestBed.inject(ActivatedRoute).data = of({ employee: sampleWithoutData });
      const fixture = await render();

      expect(fixture.nativeElement.querySelector('#save-entity')).not.toBeNull();
    });

    it('should accept empty options', async () => {
      const fixture = TestBed.createComponent(EmployeeUpdate);
      flushAll(null);
      await fixture.whenStable();

      expect(fixture.nativeElement.querySelector('#save-entity')).not.toBeNull();
    });

    it('should show the form of a new entity', async () => {
      TestBed.inject(ActivatedRoute).data = of({});
      const fixture = await render();

      expect(fixture.nativeElement.querySelector('#save-entity')).not.toBeNull();
    });

    it('should show the messages of the validations once the fields are touched', async () => {
      TestBed.inject(ActivatedRoute).data = of({});
      const fixture = await render();

      expect(fixture.nativeElement.querySelector('small.text-danger')).toBeNull();

      // The fields get every error their messages read, then one none of them reads, once changed and once touched.
      const { editForm } = fixture.componentInstance;
      const fields = [editForm.firstName, editForm.lastName, editForm.email, editForm.phoneNumber];
      const showErrors = async (kinds: string[]): Promise<void> => {
        await submit(editForm, {
          action: () => Promise.resolve(fields.flatMap(fieldTree => kinds.map(kind => ({ kind, fieldTree })))),
          ignoreValidators: 'all',
        });
        await fixture.whenStable();
      };
      fields.forEach(field => field().markAsDirty());
      await showErrors(['required', 'minLength', 'maxLength', 'minBytes', 'maxBytes', 'min', 'max', 'pattern', 'email', 'parse']);

      expect(fixture.nativeElement.querySelector('small.text-danger')).not.toBeNull();

      // Touched, not changed, with an error no message reads: the messages of the validators of the fields only.
      editForm().reset();
      await showErrors(['other']);

      const messages = (): NodeListOf<HTMLElement> =>
        (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLElement>('small.text-danger:not([hidden])');
      const shownErrors = (): string[] =>
        fields
          .map(field => field().errors())
          .flatMap(errors => [...new Set(errors.map(error => error.kind))])
          // No message tells an error of the date picker itself.
          .filter(kind => !['other', 'ngbDate'].includes(kind));
      expect(messages()).toHaveLength(shownErrors().length);

      // The values of an entity leave no field without what it requires.
      fixture.componentInstance.employeeModel.set(TestBed.inject(EmployeeFormService).createEmployeeFormModel(sample));
      await showErrors(['other']);

      expect(shownErrors()).not.toContain('required');
      expect(messages()).toHaveLength(shownErrors().length);
    });

    it('should save the form', async () => {
      const fixture = await render();
      const previousState = vi.spyOn(fixture.componentInstance, 'previousState');

      // The save is what is tested, whatever the validity of the sample.
      fixture.componentInstance.save();
      flushAll(sample);

      expect(previousState).toHaveBeenCalled();
    });

    it('should disable the save while saving', async () => {
      const fixture = await render();
      vi.spyOn(fixture.componentInstance, 'previousState');
      const saveButton: HTMLButtonElement = fixture.nativeElement.querySelector('#save-entity');

      // The save is what is tested, whatever the validity of the sample.
      const submission = submit(fixture.componentInstance.editForm, {
        action: () => fixture.componentInstance.save(),
        ignoreValidators: 'all',
      });
      TestBed.tick();

      expect(saveButton.disabled).toBe(true);

      flushAll(sample);
      await submission;
      await fixture.whenStable();

      expect(saveButton.disabled).toBe(false);
    });

    it('should accept the actions', async () => {
      const fixture = await render();

      await clickAll(fixture, 'a:not([href]), button[type="button"]');
      fixture.nativeElement
        .querySelectorAll('input[type="file"]')
        .forEach((input: HTMLElement) => input.dispatchEvent(new Event('change')));

      expect(fixture.nativeElement.querySelector('#save-entity')).not.toBeNull();
    });
  });

  describe('delete', () => {
    const render = async (entity?: typeof sample): Promise<ComponentFixture<EmployeeDeleteDialog>> => {
      const fixture = TestBed.createComponent(EmployeeDeleteDialog);
      fixture.componentInstance.employee = entity;
      await fixture.whenStable();
      return fixture;
    };

    it('should show nothing without an entity', async () => {
      const fixture = await render();

      expect(fixture.nativeElement.querySelector('form')).toBeNull();
    });

    it('should dismiss the dialog when cancelled', async () => {
      const dismiss = vi.spyOn(TestBed.inject(NgbActiveModal), 'dismiss');
      const fixture = await render(sample);

      await clickAll(fixture, '.btn-secondary');

      expect(dismiss).toHaveBeenCalled();
    });

    it('should close the dialog when confirmed', async () => {
      const close = vi.spyOn(TestBed.inject(NgbActiveModal), 'close');
      const fixture = await render(sample);

      fixture.nativeElement.querySelector('form').dispatchEvent(new Event('submit'));
      flushAll(null);

      expect(close).toHaveBeenCalled();
    });
  });
});
