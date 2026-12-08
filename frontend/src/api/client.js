const API_BASE = import.meta.env.VITE_API_BASE_URL || '';

export class ApiError extends Error {
  constructor(status, error, message, fieldErrors = null) {
    super(message || 'Request failed');
    this.status = status;
    this.error = error;
    this.fieldErrors = fieldErrors;
  }
}

async function request(path, options = {}) {
  const token = localStorage.getItem('erp_token');
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {}),
  };
  if (token && !headers.Authorization) {
    headers.Authorization = `Bearer ${token}`;
  }

  let response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers,
    });
  } catch {
    throw new ApiError(0, 'Network Error', 'Unable to reach backend server. Ensure Spring Boot is running on port 8080.');
  }

  const contentType = response.headers.get('content-type') || '';
  const data = contentType.includes('application/json') ? await response.json() : null;

  if (!response.ok) {
    throw new ApiError(
      data?.status || response.status,
      data?.error || response.statusText,
      data?.message || `HTTP ${response.status} error`,
      data?.fieldErrors || null
    );
  }

  return data;
}

export const api = {
  getAuthConfig: () => request('/api/auth/config', { method: 'GET' }),
  loginWithGoogle: (payload) =>
    request('/api/auth/google', { method: 'POST', body: JSON.stringify(payload) }),
  getMyProfile: () => request('/api/employee/me', { method: 'GET' }),
  getMySalaries: () => request('/api/employee/me/salaries', { method: 'GET' }),
  getDepartments: () => request('/api/admin/departments', { method: 'GET' }),
  getEmployees: ({ departmentId, search } = {}) => {
    const params = new URLSearchParams();
    if (departmentId) params.set('departmentId', departmentId);
    if (search && search.trim()) params.set('search', search.trim());
    const qs = params.toString();
    return request(`/api/admin/employees${qs ? `?${qs}` : ''}`, { method: 'GET' });
  },
  updateEmployeeSalary: (employeeId, payload) =>
    request(`/api/admin/employees/${employeeId}/salary`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  getDisbursements: ({ departmentId, employeeId } = {}) => {
    const params = new URLSearchParams();
    if (departmentId) params.set('departmentId', departmentId);
    if (employeeId) params.set('employeeId', employeeId);
    const qs = params.toString();
    return request(`/api/admin/salaries${qs ? `?${qs}` : ''}`, { method: 'GET' });
  },
  disburseSalaries: (payload) =>
    request('/api/admin/salaries/disburse', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  updateDisbursementRecord: (salaryId, payload) =>
    request(`/api/admin/salaries/${salaryId}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
};
