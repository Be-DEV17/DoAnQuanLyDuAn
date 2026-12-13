// ZenflowYOGA Frontend Configuration
export const API_BASE_URL =
  window.ZENFLOW_API_URL ||
  localStorage.getItem('zenflow_api_url') ||
  'http://localhost:8085';

export const FALLBACK_IMAGES = {
  hero1: 'https://images.unsplash.com/photo-1545205597-3d9d02c29597?auto=format&fit=crop&w=1800&q=85',
  hero2: 'https://images.unsplash.com/photo-1599901860904-17e6ed7083a0?auto=format&fit=crop&w=1800&q=85',
  hero3: 'https://images.unsplash.com/photo-1506126613408-eca07ce68773?auto=format&fit=crop&w=1800&q=85',
  classDefault: 'https://images.unsplash.com/photo-1506126613408-eca07ce68773?auto=format&fit=crop&w=800&q=80',
  courseDefault: 'https://images.unsplash.com/photo-1544367567-0f2fcb009e0b?auto=format&fit=crop&w=800&q=80',
  blogDefault: 'https://images.unsplash.com/photo-1552196563-55cd4e45efb3?auto=format&fit=crop&w=800&q=80',
  instructorDefault: 'https://images.unsplash.com/photo-1575052814086-f385e2e2ad1b?auto=format&fit=crop&w=600&q=80'
};

export const CLASS_CATEGORY_IMAGES = {
  YOGA_CO_BAN: 'https://images.unsplash.com/photo-1544367567-0f2fcb009e0b?auto=format&fit=crop&w=800&q=80',
  TRI_LIEU: 'https://images.unsplash.com/photo-1506126613408-eca07ce68773?auto=format&fit=crop&w=800&q=80',
  DAO_TAO_HLV: 'https://images.unsplash.com/photo-1575052814086-f385e2e2ad1b?auto=format&fit=crop&w=800&q=80',
  CHUYEN_DE: 'https://images.unsplash.com/photo-1552196563-55cd4e45efb3?auto=format&fit=crop&w=800&q=80',
  HATHA: 'https://images.unsplash.com/photo-1506126613408-eca07ce68773?auto=format&fit=crop&w=800&q=80',
  VINYASA: 'https://images.unsplash.com/photo-1599901860904-17e6ed7083a0?auto=format&fit=crop&w=800&q=80',
  YIN: 'https://images.unsplash.com/photo-1552196563-55cd4e45efb3?auto=format&fit=crop&w=800&q=80',
  ASHTANGA: 'https://images.unsplash.com/photo-1575052814086-f385e2e2ad1b?auto=format&fit=crop&w=800&q=80',
  THERAPY: 'https://images.unsplash.com/photo-1593811167562-9cef47bfc4d7?auto=format&fit=crop&w=800&q=80',
  PRENATAL: 'https://images.unsplash.com/photo-1544367567-0f2fcb009e0b?auto=format&fit=crop&w=800&q=80'
};

export const ROLE_LABELS = {
  STUDENT: 'Học viên',
  INSTRUCTOR: 'Huấn luyện viên',
  CONSULTANT: 'Tư vấn viên',
  CONTENT_EDITOR: 'Biên tập viên CMS',
  COURSE_MANAGER: 'Quản lý Khóa học',
  ACCOUNTANT: 'Kế toán',
  ADMIN: 'Quản trị viên'
};

export const BACKOFFICE_ROLES = [
  'ADMIN',
  'ACCOUNTANT',
  'COURSE_MANAGER',
  'CONTENT_EDITOR',
  'CONSULTANT',
  'INSTRUCTOR'
];
