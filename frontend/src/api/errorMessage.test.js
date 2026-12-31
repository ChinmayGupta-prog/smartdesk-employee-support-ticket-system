import { describe, expect, it } from 'vitest'
import { errorMessage } from './errorMessage'

const failed = (data) => ({ response: { data } })

describe('errorMessage', () => {
  it('shows the field name and the reason', () => {
    expect(
      errorMessage(
        failed({
          message: 'Validation failed',
          fields: { title: 'must be 160 characters or less' },
        }),
      ),
    ).toBe('Title: must be 160 characters or less')
  })
  it('shows every invalid field with a readable name', () => {
    expect(
      errorMessage(
        failed({
          message: 'Validation failed',
          fields: { fullName: 'must be filled in', categoryId: 'must be filled in' },
        }),
      ),
    ).toBe('Full name: must be filled in. Category: must be filled in')
  })
  it('keeps the normal message when no field is to blame', () => {
    expect(errorMessage(failed({ message: 'Passwords do not match', fields: {} }))).toBe(
      'Passwords do not match',
    )
  })
  it('has a fallback when the server did not answer', () => {
    expect(errorMessage(new Error('Network Error'))).toBe('Something went wrong')
  })
})
