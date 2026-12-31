const labels = {
  categoryId: 'Category',
  agentId: 'Support agent',
  employeeId: 'Employee ID',
  body: 'Comment',
  successorAdministratorId: 'Successor administrator',
}
// fullName -> "Full name"
const label = (field) =>
  labels[field] ||
  field[0].toUpperCase() + field.slice(1).replace(/[A-Z]/g, (c) => ` ${c.toLowerCase()}`)

// Form errors come back per field, so list each one. Everything else has a single message.
export const errorMessage = (e) => {
  const data = e.response?.data
  const fields = Object.entries(data?.fields || {})

  if (fields.length) {
    return fields.map(([field, reason]) => `${label(field)}: ${reason}`).join('. ')
  }

  return data?.message || 'Something went wrong'
}
