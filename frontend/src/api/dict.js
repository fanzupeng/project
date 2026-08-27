import request from '@/utils/request'

/** 症状字典（公共只读，返回 SymptomDict[]：symptomName/symptomCode/commonCauses 等） */
export function getSymptoms() {
  return request.get('/dict/symptoms')
}

/** 科室字典（公共只读，返回 DepartmentDict[]：deptName/deptCode 等） */
export function getDepartments() {
  return request.get('/dict/departments')
}
