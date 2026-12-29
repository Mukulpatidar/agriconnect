import { describe, expect, it } from 'vitest'
import { validateVehicle } from './vehicleValidation.js'

const copy = {
  required: 'Enter a vehicle type.',
  nonNegativeNumber: 'Enter a valid zero-or-greater number.'
}

describe('validateVehicle', () => {
  it('requires a vehicle type and rejects negative capacity or rate', () => {
    expect(validateVehicle({
      vehicleType: ' ',
      loadCapacityQuintals: '-1',
      indicativeRatePerKm: '-2'
    }, copy)).toEqual({
      vehicleType: copy.required,
      loadCapacityQuintals: copy.nonNegativeNumber,
      indicativeRatePerKm: copy.nonNegativeNumber
    })
  })

  it('accepts zero and optional numeric values', () => {
    expect(validateVehicle({
      vehicleType: 'Pickup',
      loadCapacityQuintals: '0',
      indicativeRatePerKm: ''
    }, copy)).toEqual({})
  })
})
