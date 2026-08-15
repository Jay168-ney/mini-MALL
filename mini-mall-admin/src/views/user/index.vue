<template>
  <div>
    <el-table :data="users" border stripe>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="nickname" label="昵称" />
      <el-table-column prop="phone" label="手机号" width="130" />
      <el-table-column prop="email" label="邮箱" />
      <el-table-column prop="role" label="角色" width="80" />
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{row}"><el-tag :type="row.status===1?'success':'danger'">{{ row.status===1?'正常':'禁用' }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="createTime" label="注册时间" width="160" />
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <el-button v-if="row.role !== 'ADMIN'" text :type="row.status===1?'danger':'success'" size="small" @click="toggleStatus(row)">
            {{ row.status===1 ? '禁用' : '启用' }}
          </el-button>
          <el-tag v-else size="small" type="info">管理员</el-tag>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getUsers, updateUserStatus } from '../../api'
import { ElMessage, ElMessageBox } from 'element-plus'
const users = ref([])
async function load() { const r = await getUsers({ page: 1, size: 50 }); users.value = r.data.records || [] }
async function toggleStatus(row) {
  const action = row.status === 1 ? '禁用' : '启用'
  await ElMessageBox.confirm(`确定${action}用户「${row.username}」？${row.status===1 ? '禁用后该用户将无法登录。' : ''}`, '提示', { type: 'warning' })
  await updateUserStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success(`已${action}`)
  load()
}
onMounted(() => load())
</script>
