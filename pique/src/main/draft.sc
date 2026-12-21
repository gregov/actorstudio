import com.actorStudio.Document

val doc1 = new Document("a", "first doc")
val doc2 = new Document("b", "second doc")
val doc3 = new Document("c", "third doc")

val l = List(doc1, doc2, doc3)

l.map(x=>x.docId).mkString(",")