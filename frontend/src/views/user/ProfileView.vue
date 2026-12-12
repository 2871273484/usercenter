<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import PageHead from '../../components/PageHead.vue'
import { updateUser } from '../../api/user'
import { useUserStore } from '../../stores/user'
import { GENDER_OPTIONS } from '../../constants'
import { formatTime, roleText } from '../../utils/format'

const userStore = useUserStore()
const saving = ref(false)
const form = reactive({
  userAccount: '',
  userName: '',
  userAvatar: '',
  gender: undefined,
})

const displayName = computed(
  () => userStore.currentUser?.userName || userStore.currentUser?.userAccount || '未命名',
)

function fill() {
  const user = userStore.currentUser || {}
  form.userAccount = user.userAccount || ''
  form.userName = user.userName || ''
  form.userAvatar = user.userAvatar || ''
  form.gender = user.gender
}

async function onSubmit() {
  saving.value = true
  try {
    await updateUser({
      id: userStore.currentUser.id,
      userAccount: form.userAccount.trim(),
      userName: form.userName.trim(),
      userAvatar: form.userAvatar.trim(),
      gender: form.gender,
    })
    await userStore.fetchCurrent(true)
    fill()
    message.success('保存成功')
  } finally {
    saving.value = false
  }
}

onMounted(fill)
</script>

<template>
  <div>
    <PageHead title="个人中心" note="修改资料后点击保存" />
    <div class="profile-grid">
      <section class="profile-intro">
        <img v-if="form.userAvatar" class="avatar-preview" :src="form.userAvatar" alt="头像" />
        <h2 class="profile-name">{{ displayName }}</h2>
        <p class="note">{{ roleText(userStore.currentUser?.userRole) }}</p>
        <p class="note">注册于 {{ formatTime(userStore.currentUser?.createTime) }}</p>
      </section>
      <a-form class="paper-panel" layout="vertical" :model="form" @finish="onSubmit">
        <a-form-item
          label="账号"
          name="userAccount"
          :rules="[{ required: true, min: 4, message: '账号至少 4 位' }]"
        >
          <a-input v-model:value="form.userAccount" />
        </a-form-item>
        <a-form-item label="昵称" name="userName">
          <a-input v-model:value="form.userName" placeholder="请输入昵称" />
        </a-form-item>
        <a-form-item label="头像" name="userAvatar">
          <a-input v-model:value="form.userAvatar" placeholder="请输入头像地址" />
        </a-form-item>
        <a-form-item label="性别" name="gender">
          <a-select v-model:value="form.gender" allow-clear :options="GENDER_OPTIONS" placeholder="请选择性别" />
        </a-form-item>
        <a-button type="primary" html-type="submit" :loading="saving">保存</a-button>
      </a-form>
    </div>
  </div>
</template>

<style scoped>
.profile-name {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  line-height: 1.4;
}
</style>
