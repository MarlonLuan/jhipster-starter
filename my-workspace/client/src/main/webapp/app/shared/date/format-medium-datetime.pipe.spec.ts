import { beforeEach, describe, expect, it } from 'vitest';
import { TestBed } from '@angular/core/testing';

import dayjs from 'dayjs/esm';

import FormatMediumDatetimePipe from './format-medium-datetime.pipe';

describe('FormatMediumDatetimePipe', () => {
  let formatMediumDatetimePipe: FormatMediumDatetimePipe;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [FormatMediumDatetimePipe] });
    formatMediumDatetimePipe = TestBed.inject(FormatMediumDatetimePipe);
  });

  it('should return an empty string when receiving undefined', () => {
    expect(formatMediumDatetimePipe.transform(undefined)).toBe('');
  });

  it('should return an empty string when receiving null', () => {
    expect(formatMediumDatetimePipe.transform(null)).toBe('');
  });

  it('should format date like this D MMM YYYY HH:mm:ss', () => {
    expect(formatMediumDatetimePipe.transform(dayjs('2020-11-16').locale('fr'))).toBe('16 Nov 2020 00:00:00');
  });

  it('should format the string of a date and time like this D MMM YYYY HH:mm:ss', () => {
    expect(formatMediumDatetimePipe.transform('2020-11-16T10:20:30')).toBe('16 Nov 2020 10:20:30');
  });
});
