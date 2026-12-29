export function validateVehicle(form, copy) {
  const errors = {}
  if (!form.vehicleType.trim()) errors.vehicleType = copy.required

  for (const field of ['loadCapacityQuintals', 'indicativeRatePerKm']) {
    const value = form[field].trim()
    if (value && (!Number.isFinite(Number(value)) || Number(value) < 0)) {
      errors[field] = copy.nonNegativeNumber
    }
  }

  return errors
}
