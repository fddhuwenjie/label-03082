<template>
  <div class="h-full flex flex-col">
    <header class="flex items-center justify-between px-6 py-4 border-b border-white/10">
      <div class="flex items-center gap-4">
        <button @click="goBack" class="btn-ghost flex items-center gap-2 whitespace-nowrap">
          <ArrowLeft class="w-5 h-5 flex-shrink-0" />
          <span>返回</span>
        </button>
        <span class="text-slate-500">|</span>
        <span class="text-sm text-slate-500">{{ isEdit ? '编辑笔记' : '新建笔记' }}</span>
      </div>
      <div class="flex items-center gap-2 flex-nowrap">
        <span class="text-sm text-slate-500 mr-2">{{ charCount }} 字</span>
        <button 
          v-if="isEdit"
          @click="handleToggleFavorite"
          class="btn-icon"
          :class="{ 'text-amber-400': form.isFavorited }"
          title="收藏"
        >
          <Star class="w-5 h-5" :fill="form.isFavorited ? 'currentColor' : 'none'" />
        </button>
        <button 
          v-if="isEdit"
          @click="handleTogglePin"
          class="btn-icon"
          :class="{ 'text-indigo-400': form.isPinned }"
          title="置顶"
        >
          <Pin class="w-5 h-5" />
        </button>
        <button 
          v-if="isEdit"
          @click="handleToggleArchive"
          class="btn-icon"
          :class="{ 'text-purple-400': form.isArchived }"
          title="归档"
        >
          <Archive class="w-5 h-5" />
        </button>
        <button 
          v-if="isEdit"
          @click="handleDelete"
          class="btn-icon text-slate-500 hover:text-red-400"
          title="删除"
        >
          <Trash2 class="w-5 h-5" />
        </button>
        <button @click="handleSave" class="btn-primary flex items-center whitespace-nowrap ml-2" :disabled="saving">
          <Save class="w-4 h-4 mr-2 flex-shrink-0" />
          <span>{{ saving ? '保存中...' : '保存' }}</span>
        </button>
      </div>
    </header>

    <div class="flex-1 overflow-auto p-6">
      <div class="max-w-4xl mx-auto">
        <input 
          v-model="form.title"
          type="text"
          placeholder="请输入标题..."
          class="w-full text-3xl font-bold bg-transparent border-none outline-none text-slate-100 placeholder-slate-600 mb-6"
        />

        <div class="flex items-center gap-4 mb-6">
          <div class="flex items-center gap-2">
            <Folder class="w-4 h-4 text-slate-500" />
            <el-select 
              v-model="form.categoryId" 
              placeholder="选择分类" 
              class="w-40"
              clearable
            >
              <el-option 
                v-for="cat in noteStore.categories" 
                :key="cat.id" 
                :label="cat.name" 
                :value="cat.id"
              />
            </el-select>
          </div>
          <div class="flex items-center gap-2">
            <Tag class="w-4 h-4 text-slate-500" />
            <el-select 
              v-model="form.tagIds" 
              placeholder="选择标签" 
              multiple 
              class="w-60"
              clearable
            >
              <el-option 
                v-for="tag in noteStore.tags" 
                :key="tag.id" 
                :label="tag.name" 
                :value="tag.id"
              />
            </el-select>
          </div>
        </div>

        <textarea
          v-model="form.content"
          placeholder="开始写作..."
          class="w-full h-[calc(100vh-300px)] bg-transparent border-none outline-none text-slate-300 placeholder-slate-600 resize-none text-lg leading-relaxed"
        ></textarea>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useNoteStore } from '@/stores/note'
import { noteApi } from '@/api'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Star, Pin, Archive, Trash2, Save, Folder, Tag } from 'lucide-vue-next'
import { ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const noteStore = useNoteStore()

const isEdit = computed(() => !!route.params.id)
const saving = ref(false)

const form = ref({
  title: '',
  content: '',
  categoryId: null,
  tagIds: [],
  isFavorited: false,
  isPinned: false,
  isArchived: false
})

const charCount = computed(() => {
  return (form.value.content || '').replace(/\s/g, '').length
})

onMounted(async () => {
  await Promise.all([
    noteStore.fetchCategories(),
    noteStore.fetchTags()
  ])
  
  if (isEdit.value) {
    const res = await noteApi.get(route.params.id)
    const note = res.data
    form.value = {
      title: note.title,
      content: note.content,
      categoryId: note.categoryId,
      tagIds: (note.tags || []).map(t => t.id),
      isFavorited: note.isFavorited,
      isPinned: note.isPinned,
      isArchived: note.isArchived
    }
  }
})

function goBack() {
  router.back()
}

async function handleSave() {
  if (!form.value.title.trim()) {
    ElMessage.warning('请输入标题')
    return
  }
  
  saving.value = true
  try {
    const data = {
      title: form.value.title,
      content: form.value.content,
      categoryId: form.value.categoryId,
      tagIds: form.value.tagIds
    }
    
    if (isEdit.value) {
      await noteApi.update(route.params.id, data)
      ElMessage.success('保存成功')
      noteStore.fetchStats()
    } else {
      await noteApi.create(data)
      ElMessage.success('创建成功')
      noteStore.fetchStats()
      router.replace('/notes')
    }
  } finally {
    saving.value = false
  }
}

async function handleToggleFavorite() {
  await noteApi.toggleFavorite(route.params.id)
  form.value.isFavorited = !form.value.isFavorited
  ElMessage.success(form.value.isFavorited ? '已收藏' : '已取消收藏')
  noteStore.fetchStats()
}

async function handleTogglePin() {
  await noteApi.togglePin(route.params.id)
  form.value.isPinned = !form.value.isPinned
  ElMessage.success(form.value.isPinned ? '已置顶' : '已取消置顶')
}

async function handleToggleArchive() {
  await noteApi.toggleArchive(route.params.id)
  form.value.isArchived = !form.value.isArchived
  ElMessage.success(form.value.isArchived ? '已归档' : '已取消归档')
  noteStore.fetchStats()
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm('确定要删除这篇笔记吗？删除后可在回收站恢复。', '提示', {
      type: 'warning'
    })
    await noteApi.delete(route.params.id)
    ElMessage.success('已移至回收站')
    noteStore.fetchStats()
    router.replace('/notes')
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}
</script>
