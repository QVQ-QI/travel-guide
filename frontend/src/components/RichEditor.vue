<template>
  <div class="rich-editor">
    <Toolbar
      class="re-toolbar"
      :editor="editorRef"
      :default-config="toolbarConfig"
      mode="default"
    />
    <div class="re-body-wrap" :style="{ height: bodyHeight + 'px' }">
      <Editor
        class="re-body"
        :model-value="modelValue"
        :default-config="editorConfig"
        mode="default"
        @on-created="onCreated"
        @on-change="onChange"
      />
    </div>
  </div>
</template>

<script setup>
import '@wangeditor/editor/dist/css/style.css'
import { ref, shallowRef, computed, onBeforeUnmount } from 'vue'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../stores/user'

const props = defineProps({
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: '写点什么…' },
  height: { type: Number, default: 520 }
})
const emit = defineEmits(['update:modelValue'])
const store = useUserStore()

// 编辑器实例不放进响应式，否则 Vue 的 Proxy 会破坏它内部的 DOM 引用
const editorRef = shallowRef()

// 手机屏幕窄，工具栏按钮要收敛，否则光工具栏就吃掉 200px
const isMobile = typeof window !== 'undefined' && window.matchMedia('(max-width: 760px)').matches
const bodyHeight = computed(() => (isMobile ? 420 : props.height))

const toolbarConfig = {
  excludeKeys: isMobile
    ? ['group-video', 'codeBlock', 'todo', 'fullScreen', 'fontFamily', 'lineHeight',
       'emotion', 'insertTable', 'indent', 'justify', 'divider']
    : ['group-video', 'codeBlock', 'todo', 'fullScreen']
}
const editorConfig = {
  placeholder: props.placeholder,
  MENU_CONF: {
    uploadImage: {
      server: '/api/upload/image',
      fieldName: 'file',
      maxFileSize: 8 * 1024 * 1024,
      allowedFileTypes: ['image/jpeg', 'image/png', 'image/gif', 'image/webp'],
      headers: { Authorization: 'Bearer ' + (store.token || '') },
      // 后端统一返回 { code, message, data: { url } }，必须自己取出 url 再插入
      customInsert(res, insertFn) {
        const url = res && res.data ? res.data.url : null
        if (!url) {
          ElMessage.error((res && res.message) || '图片上传失败')
          return
        }
        insertFn(url, '', '')
      }
    }
  }
}

function onCreated(editor) {
  editorRef.value = editor
}
function onChange(editor) {
  emit('update:modelValue', editor.getHtml())
}
onBeforeUnmount(() => {
  const editor = editorRef.value
  if (editor) editor.destroy()
})
</script>

<style scoped>
.rich-editor {
  width: 100%;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  overflow: hidden;
  background: #fff;
}
.re-toolbar { border-bottom: 1px solid var(--line); background: var(--surface-2); }
.re-body-wrap { width: 100%; }
.re-body { height: 100%; overflow-y: hidden; }
:deep(.w-e-text-container) { background: #fff; }
:deep(.w-e-text-container [data-slate-editor]) { padding: 18px 20px; }
:deep(.w-e-text-placeholder) { top: 18px; left: 20px; font-style: normal; }
</style>
